//這是一個用於 Spring Boot 專案中的安全性設定檔
//通常用來控制使用者的登入、JWT 驗證、OAuth 登入（像是 Google 登入），以及 CORS（跨來源請求）設定。

package com.example.demo;

//👉 引入用來取得 HTTP 請求資料（例如：OAuth2 驗證時使用的資訊）。
import jakarta.servlet.http.HttpServletRequest;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
//👉 宣告這是一個 Spring 的設定類別（用來設定應用程式行為），會在應用程式啟動時自動載入。
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

//👉 這些是處理 OAuth2 第三方登入（像是 Google 登入） 所需的套件。
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;

//用來設定安全性規則，像是哪些路徑需要登入，加入 JWT 驗證過濾器等。
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

// 處理跨來源資源分享（CORS）設定，例如允許從前端網頁（如 React）存取後端 API。
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.cors.CorsConfigurationSource;

//Java 的常用集合類別，像是 List、Map 等
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

//👉 告訴 Spring 這是一個設定類別（設定安全性行為）
@Configuration
public class SecurityConfig {

    @Autowired
    private CustomOAuth2SuccessHandler successHandler;

    @Autowired
    private JwtFilter jwtFilter;

    @Autowired
    private ClientRegistrationRepository clientRegistrationRepository;
    
    @Value("${app.frontend.url:http://localhost:3000}")
    private String[] frontendUrls;

    //定義這個網站的安全規則（誰可以進入哪個 API）
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .cors(cors -> cors.configurationSource(corsConfigurationSource())) // 啟用 CORS
                .csrf(csrf -> csrf.disable()) // 停用 CSRF
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/auth/send-code", "/api/auth/verify-code").permitAll() //✅ 不用登入即可使用（發驗證碼、驗證）
                        .requestMatchers("/api/meetings/**").permitAll()//✅ 不用登入即可使用
                        .requestMatchers("/api/zoom/**").permitAll()//✅ 不用登入即可使用
                        .requestMatchers("/api/logout").permitAll()
                        .requestMatchers("/api/**").authenticated() //🔒 其餘的 API 需要 JWT 驗證
                        .anyRequest().permitAll() //其他請求（非 API 的）像是靜態資源、首頁等等一律開放
                )
                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class)

                .oauth2Login(oauth2 -> oauth2
                        .authorizationEndpoint(endpoint -> endpoint
                                .authorizationRequestResolver(
                                        customAuthorizationRequestResolver(clientRegistrationRepository)
                                )
                        )
                        .successHandler(successHandler)
                )
                .requestCache(requestCache -> requestCache
                     .requestCache(new org.springframework.security.web.savedrequest.HttpSessionRequestCache()));

        return http.build();
    }

    /**
     * 自訂 Authorization Request Resolver：
     * 為每次 Google 登入請求自動加入參數 prompt=select_account 與 include_granted_scopes=false
     */
    private OAuth2AuthorizationRequestResolver customAuthorizationRequestResolver(
            ClientRegistrationRepository clientRegistrationRepository) {

        DefaultOAuth2AuthorizationRequestResolver defaultResolver =
                new DefaultOAuth2AuthorizationRequestResolver(clientRegistrationRepository, "/oauth2/authorization");

        return new OAuth2AuthorizationRequestResolver() {
            @Override
            public OAuth2AuthorizationRequest resolve(HttpServletRequest request) {
                OAuth2AuthorizationRequest originalRequest = defaultResolver.resolve(request);
                return customizeRequest(originalRequest);
            }

            @Override
            public OAuth2AuthorizationRequest resolve(HttpServletRequest request, String clientRegistrationId) {
                OAuth2AuthorizationRequest originalRequest = defaultResolver.resolve(request, clientRegistrationId);
                return customizeRequest(originalRequest);
            }

            private OAuth2AuthorizationRequest customizeRequest(OAuth2AuthorizationRequest originalRequest) {
                if (originalRequest == null) {
                    return null;
                }

                Map<String, Object> additionalParameters = new HashMap<>(originalRequest.getAdditionalParameters());
                additionalParameters.put("prompt", "select_account"); //每次登入都跳出「選擇 Google 帳號」畫面
                additionalParameters.put("include_granted_scopes", "false"); //不要自動繼承之前使用者授權過的範圍（避免自動登入）

                return OAuth2AuthorizationRequest.from(originalRequest)
                        .additionalParameters(additionalParameters)
                        .build();
            }
        };
    }

    // CORS 設定來源，集中管理所有允許的網域、方法、headers // 需要搭配上面的.cors(cors -> {})
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOriginPatterns(Arrays.asList(frontendUrls)); //允許前端網域（React）
        config.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS"));//允許前端哪些行為
        config.setAllowedHeaders(Arrays.asList("*")); //接收任何標頭（像是 Authorization）
        config.setAllowCredentials(true); //允許附帶 cookie 或 token（如果你的前端要用 cookie 帶身份）

        //✅ 把這個設定套用到所有請求（/**）
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config); // /**：代表所有 API 路徑  //config：上面設定的 CorsConfiguration

        return source;
    }
}
