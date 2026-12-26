package com.example.vetpassport.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Oturumdaki kullanıcının kendi şifresini değiştirme formu. */
public class ChangePasswordForm {

    @NotBlank(message = "Mevcut şifrenizi giriniz.")
    private String currentPassword;

    @NotBlank(message = "Yeni şifre boş bırakılamaz.")
    @Size(min = 6, max = 64, message = "Yeni şifre 6-64 karakter olmalıdır.")
    private String newPassword;

    @NotBlank(message = "Yeni şifreyi tekrar giriniz.")
    private String confirmPassword;

    public String getCurrentPassword() { return currentPassword; }
    public void setCurrentPassword(String currentPassword) { this.currentPassword = currentPassword; }
    public String getNewPassword() { return newPassword; }
    public void setNewPassword(String newPassword) { this.newPassword = newPassword; }
    public String getConfirmPassword() { return confirmPassword; }
    public void setConfirmPassword(String confirmPassword) { this.confirmPassword = confirmPassword; }
}
