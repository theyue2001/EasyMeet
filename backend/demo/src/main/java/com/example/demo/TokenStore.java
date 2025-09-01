package com.example.demo;

//引入 @Component 註解的類型
import org.springframework.stereotype.Component;

//要用鍵值結構儲存 token（email -> accessToken），ConcurrentHashMap 提供多執行緒下的安全存取
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;


//把 TokenStore 註冊為 Spring 管理的 bean（component），可以@Autowired 注入使用。
@Component
public class TokenStore {

    // 應用程式記憶體中的 token 快取 (in-memory cache
    // static 可以讓應用程式在任何地方透過Token.get等方式直接存取
    // final : map 內容不會被重新指派
    private static final Map<String, String> accessTokenMap = new ConcurrentHashMap<>();

    // 儲存
    public static void save(String email, String accessToken) {
        accessTokenMap.put(email, accessToken);
    }
    // 根據email 從 map 中讀出 token
    public static String get(String email) {
        return accessTokenMap.get(email);
    }
}
