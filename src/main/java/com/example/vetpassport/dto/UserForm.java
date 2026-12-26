package com.example.vetpassport.dto;

import com.example.vetpassport.entity.AppUser;
import com.example.vetpassport.entity.Role;
import jakarta.validation.constraints.*;

/** Yönetici panelindeki kullanıcı ekleme / düzenleme formu. */
public class UserForm {

    private Long id;

    @NotBlank(message = "Kullanıcı adı boş bırakılamaz.")
    @Size(min = 3, max = 50, message = "Kullanıcı adı 3-50 karakter olmalıdır.")
    @Pattern(regexp = "^[a-zA-Z0-9._-]+$", message = "Kullanıcı adı yalnızca harf, rakam, nokta, tire ve alt çizgi içerebilir.")
    private String username;

    @NotBlank(message = "Ad soyad boş bırakılamaz.")
    @Size(max = 100, message = "Ad soyad en fazla 100 karakter olabilir.")
    private String fullName;

    @Email(message = "Geçerli bir e-posta adresi giriniz.")
    private String email;

    @Pattern(regexp = "^$|^[0-9 +()-]{10,20}$", message = "Geçerli bir telefon numarası giriniz (örn. 0532 000 0000).")
    private String phone;

    @NotNull(message = "Lütfen bir rol seçiniz.")
    private Role role = Role.OWNER;

    /** Yalnızca veteriner hekimler için. */
    private Long clinicId;

    /** Yeni kullanıcıda zorunlu; düzenlemede boş bırakılırsa şifre değişmez. */
    @Size(max = 64, message = "Şifre en fazla 64 karakter olabilir.")
    private String password;

    public static UserForm from(AppUser u) {
        UserForm f = new UserForm();
        f.id = u.getId();
        f.username = u.getUsername();
        f.fullName = u.getFullName();
        f.email = u.getEmail();
        f.phone = u.getPhone();
        f.role = u.getRole();
        f.clinicId = u.getClinic() != null ? u.getClinic().getId() : null;
        return f;
    }

    public boolean isNew() { return id == null; }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
    public Long getClinicId() { return clinicId; }
    public void setClinicId(Long clinicId) { this.clinicId = clinicId; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
}
