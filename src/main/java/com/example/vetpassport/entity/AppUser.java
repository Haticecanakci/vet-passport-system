package com.example.vetpassport.entity;

import jakarta.persistence.*;

import java.time.LocalDate;

/** Sisteme giriş yapan kullanıcı (yönetici, hayvan sahibi veya veteriner hekim). */
@Entity
@Table(name = "users")
public class AppUser {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String username;

    @Column(nullable = false)
    private String password;

    @Column(nullable = false, length = 100)
    private String fullName;

    @Column(unique = true, length = 120)
    private String email;

    @Column(length = 30)
    private String phone;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Role role;

    /** Kilitli kullanıcı sisteme giriş yapamaz. */
    @Column(nullable = false)
    private boolean locked = false;

    /**
     * Kayıt formundan veteriner olarak başvuran kullanıcı, yönetici onaylayana kadar giriş yapamaz.
     * (Mevcut kayıtlar için varsayılan: false)
     */
    @Column(nullable = false, columnDefinition = "boolean default false")
    private boolean pendingApproval = false;

    /** Başvuruda "Kliniğim listede yok" seçildiyse yazılan klinik adı (yönetici kliniği açınca temizlenir). */
    @Column(length = 120)
    private String requestedClinicName;

    /** Veteriner hekimin çalıştığı klinik (diğer roller için boş). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "clinic_id")
    private Clinic clinic;

    private LocalDate createdAt = LocalDate.now();

    public AppUser() {
    }

    public AppUser(String username, String password, String fullName, String email, String phone, Role role) {
        this.username = username;
        this.password = password;
        this.fullName = fullName;
        this.email = email;
        this.phone = phone;
        this.role = role;
    }

    public boolean isAdmin() { return role == Role.ADMIN; }
    public boolean isVet() { return role == Role.VET; }
    public boolean isOwner() { return role == Role.OWNER; }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPhone() { return phone; }
    /** "Hemen Ara" linkleri için: tel:+90XXXXXXXXXX */
    public String getTelUri() { return PhoneNumbers.toTelUri(phone); }
    public void setPhone(String phone) { this.phone = phone; }
    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
    public boolean isLocked() { return locked; }
    public void setLocked(boolean locked) { this.locked = locked; }
    public boolean isPendingApproval() { return pendingApproval; }
    public void setPendingApproval(boolean pendingApproval) { this.pendingApproval = pendingApproval; }
    public String getRequestedClinicName() { return requestedClinicName; }
    public void setRequestedClinicName(String requestedClinicName) { this.requestedClinicName = requestedClinicName; }
    public Clinic getClinic() { return clinic; }
    public void setClinic(Clinic clinic) { this.clinic = clinic; }
    public LocalDate getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDate createdAt) { this.createdAt = createdAt; }
}
