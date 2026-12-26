package com.example.vetpassport.controller;

import com.example.vetpassport.dto.ChangePasswordForm;
import com.example.vetpassport.dto.ResetPasswordForm;
import com.example.vetpassport.service.BusinessException;
import com.example.vetpassport.service.CurrentUserService;
import com.example.vetpassport.service.PasswordResetService;
import com.example.vetpassport.service.UserService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Şifre işlemleri: "Şifremi unuttum" (e-posta ile sıfırlama) ve kendi şifresini değiştirme. */
@Controller
public class PasswordController {

    private final PasswordResetService passwordResetService;
    private final UserService userService;
    private final CurrentUserService currentUserService;

    public PasswordController(PasswordResetService passwordResetService, UserService userService,
                              CurrentUserService currentUserService) {
        this.passwordResetService = passwordResetService;
        this.userService = userService;
        this.currentUserService = currentUserService;
    }

    /* ── Şifremi unuttum ──────────────────────────────────── */

    @GetMapping("/forgot-password")
    public String forgotPage() {
        return "auth/forgot-password";
    }

    @PostMapping("/forgot-password")
    public String forgotSubmit(@RequestParam(required = false) String usernameOrEmail, Model model,
                               RedirectAttributes ra) {
        if (usernameOrEmail == null || usernameOrEmail.isBlank()) {
            model.addAttribute("error", "Lütfen kullanıcı adınızı veya e-posta adresinizi giriniz.");
            return "auth/forgot-password";
        }
        passwordResetService.requestReset(usernameOrEmail);
        /* Hesabın var olup olmadığı belli edilmesin diye her durumda aynı mesaj gösterilir. */
        Flash.success(ra, "Bu bilgilere ait bir hesap varsa, şifre sıfırlama bağlantısı kayıtlı e-posta adresine gönderildi.");
        return "redirect:/login";
    }

    @GetMapping("/reset-password")
    public String resetPage(@RequestParam(required = false) String token, Model model, RedirectAttributes ra) {
        try {
            passwordResetService.validate(token);
        } catch (BusinessException e) {
            Flash.error(ra, e.getMessage());
            return "redirect:/forgot-password";
        }
        ResetPasswordForm form = new ResetPasswordForm();
        form.setToken(token);
        model.addAttribute("resetForm", form);
        return "auth/reset-password";
    }

    @PostMapping("/reset-password")
    public String resetSubmit(@Valid @ModelAttribute("resetForm") ResetPasswordForm form, BindingResult br,
                              RedirectAttributes ra) {
        if (!br.hasFieldErrors("confirmPassword") && form.getNewPassword() != null
                && !form.getNewPassword().equals(form.getConfirmPassword())) {
            br.rejectValue("confirmPassword", "mismatch", "Yeni şifreler birbiriyle eşleşmiyor.");
        }
        if (br.hasErrors()) {
            return "auth/reset-password";
        }
        try {
            passwordResetService.resetPassword(form.getToken(), form.getNewPassword());
        } catch (BusinessException e) {
            Flash.error(ra, e.getMessage());
            return "redirect:/forgot-password";
        }
        Flash.success(ra, "Şifreniz güncellendi. Yeni şifrenizle giriş yapabilirsiniz.");
        return "redirect:/login";
    }

    /* ── Kendi şifresini değiştirme (tüm roller) ───────────── */

    @GetMapping("/account/password")
    public String changePage(Model model) {
        model.addAttribute("passwordForm", new ChangePasswordForm());
        return "auth/change-password";
    }

    @PostMapping("/account/password")
    public String changeSubmit(@Valid @ModelAttribute("passwordForm") ChangePasswordForm form, BindingResult br,
                               RedirectAttributes ra) {
        if (!br.hasErrors()) {
            try {
                userService.changePassword(currentUserService.get().getId(), form);
                Flash.success(ra, "🔒 Şifreniz başarıyla değiştirildi.");
                return "redirect:/dashboard";
            } catch (BusinessException e) {
                FormErrors.reject(br, e);
            }
        }
        return "auth/change-password";
    }
}
