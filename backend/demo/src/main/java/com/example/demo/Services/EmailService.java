package com.example.demo.Services;

import com.example.demo.dto.ConfirmMeetingDTO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;
import java.util.*;

@Service
public class EmailService {

    private final WebClient client;
    private final boolean enabled;
    private final String from;      // 例：EasyMeet <onboarding@resend.dev>
    private final String replyTo;   // 例：你的 Gmail；使用者按「回覆」會寄到這

    public EmailService(
            @Value("${RESEND_API_KEY:}") String apiKey,
            @Value("${MAIL_FROM:EasyMeet <onboarding@resend.dev>}") String from,
            @Value("${MAIL_REPLY_TO:}") String replyTo
    ) {
        this.enabled = apiKey != null && !apiKey.isBlank();
        this.from = from;
        this.replyTo = (replyTo == null || replyTo.isBlank()) ? null : replyTo;

        this.client = WebClient.builder()
                .baseUrl("https://api.resend.com")
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .build();
    }

    private void sendHtml(String to, String subject, String html) {
        if (!enabled) throw new IllegalStateException("RESEND_API_KEY not set");

        Map<String, Object> payload = new HashMap<>();
        payload.put("from", from);
        payload.put("to", List.of(to));
        payload.put("subject", subject);
        payload.put("html", html);
        if (replyTo != null) payload.put("reply_to", replyTo);

        client.post().uri("/emails")
                .bodyValue(payload)
                .retrieve()
                .onStatus(HttpStatusCode::isError, r -> r.bodyToMono(String.class)
                        .map(msg -> new RuntimeException("Resend error: " + msg)))
                .toBodilessEntity()
                .block(Duration.ofSeconds(15));
    }

    /** 驗證碼 */
    public void sendVerificationCode(String email, String code) {
        String html = """
            <div style="font-family: Arial, sans-serif; background-color: #ffffff; padding: 30px;">
              <div style="background-color: #1e3a8a; padding: 20px; text-align: center;">
                <span style="color: #ffffff; font-size: 28px; font-weight: bold;">EasyMeet.</span>
              </div>
              <h2 style="color: #1e3a8a;">【EasyMeet.】驗證碼</h2>
              <p style="font-size: 16px;">您的驗證碼：</p>
              <p style="font-size: 32px; font-weight: bold; color: #2563eb;">%s</p>
              <p style="font-size: 16px; color: #333;">驗證碼有效 5 分鐘，請勿與任何人分享。</p>
              <p style="font-size: 14px; color: #777;">此為系統信件，請勿回覆。</p>
            </div>
        """.formatted(code);
        sendHtml(email, "【EasyMeet.】驗證碼", html);
    }

    /** 會議邀請 */
    public void sendMeetingInvitation(String to, String link, String title) {
        String html = """
          <div style="font-family: Arial, sans-serif; background:#fff; padding:30px;">
            <div style="background:#1e3a8a; padding:20px; text-align:center;">
              <span style="color:#fff; font-size:28px; font-weight:bold;">EasyMeet.</span>
            </div>
            <h2 style="color:#1e3a8a;">邀請您參與會議</h2>
            <p>會議：<strong style="color:#2563eb;">%s</strong></p>
            <p>請點擊下方連結填寫可用時間：</p>
            <p style="margin:20px 0;">
              <a href="%s" style="display:inline-block; padding:12px 24px; background:#2563eb; color:#fff; text-decoration:none; border-radius:8px;">
                開始填寫時間
              </a>
            </p>
            <p style="font-size:14px;color:#555;">若無法點擊，請複製連結：</p>
            <p style="font-size:14px;color:#555;"><a href="%s">%s</a></p>
          </div>
        """.formatted(title, link, link, link);
        sendHtml(to, "【EasyMeet.】您被邀請參與會議：「" + title + "」", html);
    }

    /** 會議確認／通知 */
    public void sendMeetingConfirmInvitation(String to, ConfirmMeetingDTO request, String title, String link) {
        String participants = String.join(", ", request.getEmails());
        String html = """
            <div style="font-family: Arial, sans-serif; background-color: #ffffff; padding: 30px;">
              <div style="background-color: #1e3a8a; padding: 20px; text-align: center;">
                <span style="color: #ffffff; font-size: 28px; font-weight: bold;">EasyMeet.</span>
              </div>
              <div style="padding: 20px;">
                <h2 style="color: #1e3a8a; margin-bottom: 16px;">會議通知</h2>
                <p><strong>會議主題：</strong><span style="color:#2563eb;font-weight:bold;">%s</span></p>
                <p><strong>主持人：</strong>%s</p>
                <p><strong>參加者：</strong>%s</p>
                <p><strong>時間：</strong>%s - %s</p>
                <p><strong>平台：</strong>%s</p>
                <p style="margin: 20px 0;">
                  <a href="%s" style="display:inline-block; padding:12px 24px; background:#2563eb; color:#fff; text-decoration:none; border-radius:6px;">
                    加入會議
                  </a>
                </p>
                <p style="font-size: 14px; color: #555;">若按鈕無法點擊，請複製連結：</p>
                <p style="font-size: 14px; color: #555;"><a href="%s">%s</a></p>
              </div>
            </div>
        """.formatted(
                request.getMeetingTitle(),
                request.getHost(),
                participants,
                request.getStartTime(),
                request.getEndTime(),
                request.getPlatform(),
                link, link, link
        );
        sendHtml(to, "【會議確認通知】" + title, html);
    }
}
