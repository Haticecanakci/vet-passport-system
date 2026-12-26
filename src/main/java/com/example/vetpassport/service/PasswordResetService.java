package com.example.vetpassport.service;

import com.example.vetpassport.entity.AppUser;
import com.example.vetpassport.entity.PasswordResetToken;
import com.example.vetpassport.repository.PasswordResetTokenRepository;
import com.example.vetpassport.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Optional;

/** "Şifremi unuttum": e-postaya tek kullanımlık, süreli sıfırlama bağlantısı gönderir. */
@Service
@Transactional(readOnly = true)
public class PasswordResetService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final MailService mailService;
    private final PasswordEncoder passwordEncoder;
    private final String baseUrl;
    private final int expiryMinutes;

    public PasswordResetService(UserRepository userRepository, PasswordResetTokenRepository tokenRepository,
                                MailService mailService, PasswordEncoder passwordEncoder,
                                @Value("${app.base-url:http://localhost:8080}") String baseUrl,
                                @Value("${app.password-reset.expiry-minutes:30}") int expiryMinutes) {
        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.mailService = mailService;
        this.passwordEncoder = passwordEncoder;
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.expiryMinutes = expiryMinutes;
    }

    /**
     * Kullanıcı adı veya e-postaya ait hesap varsa sıfırlama maili gönderir.
     * Hesabın var olup olmadığı dışarıya belli edilmez (çağıran her durumda aynı mesajı gösterir).
     */
    @Transactional
    public void requestReset(String usernameOrEmail) {
        if (usernameOrEmail == null || usernameOrEmail.isBlank()) {
            return;
        }
        String key = usernameOrEmail.trim();
        Optional<AppUser> found = userRepository.findByUsername(key)
                .or(() -> userRepository.findByEmailIgnoreCase(key));
        if (found.isEmpty()) {
            return;
        }
        AppUser user = found.get();
        /* E-postası olmayan veya yönetici tarafından kilitlenmiş hesaba bağlantı gönderilmez. */
        if (user.getEmail() == null || user.getEmail().isBlank() || user.isLocked()
                || user.isPendingApproval()) {
            return;
        }

        tokenRepository.deleteByUser(user);
        String token = newToken();
        tokenRepository.save(new PasswordResetToken(token, user, LocalDateTime.now().plusMinutes(expiryMinutes)));

        String link = baseUrl + "/reset-password?token=" + token;
        String body = """
                Merhaba %s,

                VetPassport hesabınız (%s) için şifre sıfırlama talebinde bulunuldu.
                Yeni şifrenizi belirlemek için aşağıdaki bağlantıya tıklayınız:

                %s

                Bu bağlantı %d dakika geçerlidir ve yalnızca bir kez kullanılabilir.
                Bu talebi siz yapmadıysanız bu e-postayı dikkate almayınız; şifreniz değişmez.

                VetPassport
                """.formatted(user.getFullName(), user.getUsername(), link, expiryMinutes);
        mailService.send(user.getEmail(), "VetPassport – Şifre Sıfırlama", body);
    }

    /** Bağlantı geçerliyse sahibini döndürür, değilse hata fırlatır. */
    public AppUser validate(String token) {
        return findValid(token).getUser();
    }

    @Transactional
    public AppUser resetPassword(String token, String newPassword) {
        PasswordResetToken t = findValid(token);
        AppUser user = t.getUser();
        user.setPassword(passwordEncoder.encode(newPassword));
        t.setUsed(true);
        return user;
    }

    private PasswordResetToken findValid(String token) {
        return Optional.ofNullable(token)
                .filter(s -> !s.isBlank())
                .flatMap(tokenRepository::findByToken)
                .filter(PasswordResetToken::isValid)
                .orElseThrow(() -> new BusinessException(
                        "Şifre sıfırlama bağlantısı geçersiz veya süresi dolmuş. Lütfen yeni bir bağlantı isteyiniz."));
    }

    private static String newToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
