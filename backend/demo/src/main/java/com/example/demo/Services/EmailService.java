package com.example.demo.Services;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.RequestBody;

import com.example.demo.dto.ConfirmMeetingDTO;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.mail.javamail.MimeMessageHelper;

@Service
public class EmailService {

    private final JavaMailSender mailSender;

    // 使用 constructor 注入
    @Autowired
    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    /**
     * ✅ 發送驗證碼 Email（HTML 格式）
     */
    public void sendVerificationCode(String email, String code) {
        MimeMessage message = mailSender.createMimeMessage();

        try {
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setTo(email);
            helper.setSubject("【EasyMeet.】驗證碼");

            String htmlContent = String.format("""
                <div style="font-family: Arial, sans-serif; background-color: #ffffff; padding: 30px;">
                    <div style="background-color: #1e3a8a; padding: 20px; text-align: center;">
                        <span style="color: #ffffff; font-size: 28px; font-weight: bold;">EasyMeet.</span>
                    </div>
                    <h2 style="color: #1e3a8a;">【EasyMeet.】驗證碼</h2>
                    <p style="font-size: 16px;">您的 <strong style="color: #2563eb;">驗證碼</strong></p>
                    <p style="font-size: 32px; font-weight: bold; color: #2563eb;">%s</p>
                    <p style="font-size: 16px; color: #333;">驗證碼的有效時間為 5 分鐘。請勿與任何人分享此驗證碼。</p>
                    <p style="font-size: 16px; color: #333;">
                        若非您本人操作，請忽視這則訊息。
                    </p>
                    <p style="font-size: 14px; font-style: italic; color: #777;">這是一條自動發送的訊息，請勿回覆。</p>
                </div>
                """, code);

            helper.setText(htmlContent, true); // true 表示 HTML 格式

            mailSender.send(message);
            System.out.println("✅ 驗證碼已寄出到 " + email);
        } catch (MessagingException e) {
            e.printStackTrace();
        }
    }

    /**
     * ✅ 發送會議邀請信（純文字格式）
     */
    public void sendMeetingInvitation(String to, String link, String title) {
        MimeMessage message = mailSender.createMimeMessage();

        try {
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setTo(to);
            helper.setSubject("【EasyMeet.】您被邀請參與會議：「" + title + "」");

            String htmlContent = String.format("""
            <div style="font-family: Arial, sans-serif; background-color: #ffffff; padding: 30px;">
                <div style="background-color: #1e3a8a; padding: 20px; text-align: center;">
                    <span style="color: #ffffff; font-size: 28px; font-weight: bold;">EasyMeet.</span>
                </div>
                <h2 style="color: #1e3a8a;">邀請您參與會議</h2>
                <p style="font-size: 16px; color: #333;">您被邀請參加會議：<strong style="color: #2563eb;">%s</strong></p>
                <p style="font-size: 16px; color: #333;">請點擊下方連結填寫您的可用時間：</p>
                <p style="margin: 20px 0;">
                    <a href="%s" style="display: inline-block; padding: 12px 24px; background-color: #2563eb; color: #fff; text-decoration: none; border-radius: 8px; font-size: 16px;">
                        開始填寫時間
                    </a>
                </p>
                <p style="font-size: 14px; color: #555;">若按鈕無法點擊，請將以下連結複製至瀏覽器開啟：</p>
                <p style="font-size: 14px; color: #555;"><a href="%s">%s</a></p>
                <p style="font-size: 14px; font-style: italic; color: #777;">這是一封自動發送的邀請信，請勿回覆。</p>
            </div>
        """, title, link, link, link);

            helper.setText(htmlContent, true);
            mailSender.send(message);
            System.out.println("✅ 已寄出會議邀請給 " + to);
        } catch (MessagingException e) {
            e.printStackTrace();
        }
    }


     /**
     * ✅ 發送確認會議連結
     */
    public void sendMeetingConfirmInvitation(String to, @RequestBody ConfirmMeetingDTO request, String title, String link) {
        MimeMessage message = mailSender.createMimeMessage();
        // message.setText(content);
        // mailSender.send(message);
         
        try {
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setTo(to);
            helper.setSubject("【會議確認通知】" + title);

            String htmlContent = String.format("""
            <html>
                <div style="font-family: Arial, sans-serif; background-color: #ffffff; padding: 30px;">

                <!-- Header -->
                <div style="background-color: #1e3a8a; padding: 20px; text-align: center;">
                    <span style="color: #ffffff; font-size: 28px; font-weight: bold;">EasyMeet.</span>
                </div>

                <!-- Content -->
                <div style="padding: 30px;">
                    <h2 style="color: #1e3a8a; margin-bottom: 20px;">會議通知</h2>
                    
                    <p style="font-size: 16px; color: #333; margin: 8px 0;">
                    <strong>會議主題：</strong><span style="color: #2563eb; font-weight: bold;">%s</span>
                    </p>
                    <p style="font-size: 16px; color: #333; margin: 8px 0;">
                    <strong>主持人：</strong>%s
                    </p>
                    <p style="font-size: 16px; color: #333; margin: 8px 0;">
                    <strong>參加者：</strong>%s
                    </p>
                    <p style="font-size: 16px; color: #333; margin: 8px 0;">
                    <strong>時間：</strong>%s - %s
                    </p>
                    <p style="font-size: 16px; color: #333; margin: 8px 0;">
                    <strong>平台：</strong>%s
                    </p>

                    <!-- 會議連結按鈕 -->
                    <p style="margin: 20px 0;">
                        <a href="%s" style="color: #ffffff; background-color: #2563eb; padding: 12px 24px; border-radius: 6px; text-decoration: none; font-size: 16px; display: inline-block;">
                            加入會議
                        </a>
                    </p>
                    <p style="font-size: 14px; color: #555;">若按鈕無法點擊，請將以下連結複製至瀏覽器開啟：</p>
                    <p style="font-size: 14px; color: #555;"><a href="%s">%s</a></p>
                    <p style="font-size: 14px; font-style: italic; color: #777; margin-top: 30px;">
                    請準時參加！這是一封自動發送的訊息，請勿回覆。
                    </p>
                </div>
                </div>
            </html>
            """,
                request.getMeetingTitle(),
                request.getHost(),
                String.join(", ", request.getEmails()),
                request.getStartTime(),
                request.getEndTime(),
                request.getPlatform(),
                link,
                link,
                link,
                link
                );
            helper.setText(htmlContent, true); // true 表示 HTML 格式
            mailSender.send(message);
        } catch (MessagingException e) {
            e.printStackTrace();
        }
    }

}
