package com.example.vetpassport.dto;

import com.example.vetpassport.entity.Role;
import jakarta.validation.constraints.*;

/** Giriş sayfasındaki "Kayıt Ol" formu. */
public class RegisterForm {

    @NotNull(message = "Lütfen kayıt türünü seçiniz.")
    private Role role = Role.OWNER;

    @NotBlank(message = "Ad soyad boş bırakılamaz.")
    @Size(max = 100, message = "Ad soyad en fazla 100 karakter olabilir.")
    private String fullName;

    @NotBlank(message = "Kullanıcı adı boş bırakılamaz.")
    @Size(min = 3, max = 50, message = "Kullanıcı adı 3-50 karakter olmalıdır.")
    @Pattern(regexp = "^[a-zA-Z0-9._-]+$", message = "Kullanıcı adı yalnızca harf, rakam, nokta, tire ve alt çizgi içerebilir.")
    private String username;

    @NotBlank(message = "E-posta adresi boş bırakılamaz.")
    @Email(message = "Geçerli bir e-posta adresi giriniz.")
    private String email;

    @NotBlank(message = "Telefon numarası boş bırakılamaz.")
    @Pattern(regexp = "^[0-9 +()-]{10,20}$", message = "Geçerli bir telefon numarası giriniz (örn. 0532 000 0000).")
    private String phone;

    @NotBlank(message = "Şifre boş bırakılamaz.")
    @Size(min = 6, max = 64, message = "Şifre en az 6 karakter olmalıdır.")
    private String password;

    /** Yalnızca veteriner başvurusunda: seçilen klinik (0 = "Kliniğim listede yok"). */
    private Long clinicId;

    /** "Kliniğim listede yok" seçildiyse klinik adı. */
    @Size(max = 120, message = "Klinik adı en fazla 120 karakter olabilir.")
    private String clinicName;

    @AssertTrue(message = "Devam etmek için kullanım şartlarını onaylamalısınız.")
    private boolean termsAccepted;

    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public Long getClinicId() { return clinicId; }
    public void setClinicId(Long clinicId) { this.clinicId = clinicId; }
    public String getClinicName() { return clinicName; }
    public void setClinicName(String clinicName) { this.clinicName = clinicName; }
    public boolean isTermsAccepted() { return termsAccepted; }
    public void setTermsAccepted(boolean termsAccepted) { this.termsAccepted = termsAccepted; }
}
