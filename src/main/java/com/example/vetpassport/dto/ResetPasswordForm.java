package com.example.vetpassport.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** E-postadaki bağlantıyla açılan "yeni şifre belirle" formu. */
public class ResetPasswordForm {

    private String token;

    @NotBlank(message = "Yeni şifre boş bırakılamaz.")
    @Size(min = 6, max = 64, message = "Yeni şifre 6-64 karakter olmalıdır.")
    private String newPassword;

    @NotBlank(message = "Yeni şifreyi tekrar giriniz.")
    private String confirmPassword;

    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }
    public String getNewPassword() { return newPassword; }
    public void setNewPassword(String newPassword) { this.newPassword = newPassword; }
    public String getConfirmPassword() { return confirmPassword; }
    public void setConfirmPassword(String confirmPassword) { this.confirmPassword = confirmPassword; }
}
