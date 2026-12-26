package com.example.vetpassport.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/**
 * Düz metin e-posta gönderir. SMTP kimlik bilgileri (MAIL_USERNAME / MAIL_PASSWORD)
 * tanımlı değilse ya da gönderim başarısız olursa mesaj uygulama konsoluna yazılır.
 */
@Service
public class MailService {

    private static final Logger log = LoggerFactory.getLogger(MailService.class);

    private final JavaMailSender mailSender;
    private final String from;

    public MailService(JavaMailSender mailSender, @Value("${spring.mail.username:}") String from) {
        this.mailSender = mailSender;
        this.from = from;
    }

    public boolean isConfigured() {
        return from != null && !from.isBlank();
    }

    /** @return mail gerçekten gönderildiyse true */
    public boolean send(String to, String subject, String body) {
        if (!isConfigured()) {
            log.warn("""

                    ===== E-POSTA (SMTP ayarlı değil, gönderilmedi) =====
                    Alıcı : {}
                    Konu  : {}
                    {}
                    =====================================================""", to, subject, body);
            return false;
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom("VetPassport <" + from + ">");
            message.setTo(to);
            message.setSubject(subject);
            message.setText(body);
            mailSender.send(message);
            log.info("E-posta gönderildi: {} ({})", to, subject);
            return true;
        } catch (MailException e) {
            log.error("E-posta gönderilemedi ({}): {}. İçerik aşağıda:\n{}", to, e.getMessage(), body);
            return false;
        }
    }
}
