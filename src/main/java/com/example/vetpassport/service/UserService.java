package com.example.vetpassport.service;

import com.example.vetpassport.dto.ChangePasswordForm;
import com.example.vetpassport.dto.RegisterForm;
import com.example.vetpassport.dto.UserForm;
import com.example.vetpassport.entity.*;
import com.example.vetpassport.repository.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;
    private final ClinicRepository clinicRepository;
    private final PetRepository petRepository;
    private final AppointmentRepository appointmentRepository;
    private final ExamRepository examRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final AppointmentCancellationService cancellationService;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, ClinicRepository clinicRepository,
                       PetRepository petRepository, AppointmentRepository appointmentRepository,
                       ExamRepository examRepository, PasswordResetTokenRepository tokenRepository,
                       AppointmentCancellationService cancellationService, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.clinicRepository = clinicRepository;
        this.petRepository = petRepository;
        this.appointmentRepository = appointmentRepository;
        this.examRepository = examRepository;
        this.tokenRepository = tokenRepository;
        this.cancellationService = cancellationService;
        this.passwordEncoder = passwordEncoder;
    }

    /* ── Sorgular ─────────────────────────────────────────── */

    public AppUser getByUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new NotFoundException("Kullanıcı bulunamadı."));
    }

    public AppUser get(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new NotFoundException("Kullanıcı bulunamadı."));
    }

    /** Filtre: q = ad/kullanıcı adı/e-posta, role, status = ACTIVE | LOCKED | PENDING. */
    public List<AppUser> search(String q, Role role, String status) {
        Boolean locked = null;
        Boolean pending = null;
        if ("ACTIVE".equals(status)) { locked = false; pending = false; }
        if ("LOCKED".equals(status)) locked = true;
        if ("PENDING".equals(status)) pending = true;
        return userRepository.search(blankToNull(q), role, locked, pending);
    }

    public List<AppUser> owners() {
        return userRepository.findByRoleOrderByFullNameAsc(Role.OWNER);
    }

    /** Onaylanmış hekimler (onay bekleyen başvurular hariç). */
    public List<AppUser> vets() {
        return userRepository.findByRoleOrderByFullNameAsc(Role.VET).stream()
                .filter(v -> !v.isPendingApproval())
                .toList();
    }

    /** Kliniğin tüm hekimleri (kilitli olanlar dahil) – randevu listesi filtresi için. */
    public List<AppUser> vetsOfClinicAll(Clinic clinic) {
        return userRepository.findByRoleAndClinicOrderByFullNameAsc(Role.VET, clinic);
    }

    /** Randevu formundaki hekim listesi: kilitli ve onay bekleyen hesaplar randevu alamaz, listelenmez. */
    public List<AppUser> vetsOfClinic(Clinic clinic) {
        return userRepository.findByRoleAndClinicAndLockedFalseAndPendingApprovalFalseOrderByFullNameAsc(Role.VET, clinic);
    }

    public long count() { return userRepository.count(); }
    public long countByRole(Role role) { return userRepository.countByRole(role); }
    public long countLocked() { return userRepository.countByLockedTrue(); }
    public long countPendingApproval() { return userRepository.countByPendingApprovalTrue(); }

    /** Hekimin iptal edilecek bekleyen (onaylı) randevu sayısı; kilitleme/silme onayında gösterilir. */
    public long pendingAppointmentCount(AppUser user) {
        return user.isVet() ? cancellationService.countPendingForVet(user) : 0;
    }

    /* ── Kayıt (giriş sayfası) ────────────────────────────── */

    @Transactional
    public AppUser register(RegisterForm form) {
        if (form.getRole() == Role.ADMIN) {
            throw new BusinessException("role", "Yönetici hesabı kayıt formundan oluşturulamaz.");
        }
        checkUnique(form.getUsername(), form.getEmail(), null);
        AppUser user = new AppUser(form.getUsername().trim(), passwordEncoder.encode(form.getPassword()),
                form.getFullName().trim(), form.getEmail().trim(), form.getPhone().trim(), form.getRole());

        /* Veteriner başvurusu: klinik zorunlu, hesap yönetici onayına kadar "onay bekliyor" kalır. */
        if (form.getRole() == Role.VET) {
            if (form.getClinicId() == null) {
                throw new BusinessException("clinicId", "Lütfen çalıştığınız kliniği seçiniz.");
            }
            if (form.getClinicId() == 0L) {
                if (isBlank(form.getClinicName())) {
                    throw new BusinessException("clinicName", "Lütfen kliniğinizin adını yazınız.");
                }
                user.setRequestedClinicName(form.getClinicName().trim());
            } else {
                user.setClinic(clinicRepository.findById(form.getClinicId())
                        .orElseThrow(() -> new BusinessException("clinicId", "Seçilen klinik bulunamadı.")));
            }
            user.setPendingApproval(true);
        }
        return userRepository.save(user);
    }

    /** Veteriner başvurusunu onaylar: kliniği atanmış olmalıdır. */
    @Transactional
    public AppUser approve(Long id) {
        AppUser user = get(id);
        if (!user.isPendingApproval()) {
            throw new BusinessException("Bu kullanıcının onay bekleyen bir başvurusu yok.");
        }
        if (user.isVet() && user.getClinic() == null) {
            throw new BusinessException(user.getFullName() + " için önce bir klinik atanmalıdır. "
                    + "Kullanıcıyı düzenleyip kliniğini seçiniz (klinik listede yoksa önce Klinikler sayfasından ekleyiniz).");
        }
        user.setPendingApproval(false);
        user.setRequestedClinicName(null);
        return user;
    }

    /** Veteriner başvurusunu reddeder: başvuru (hesap) silinir. */
    @Transactional
    public AppUser reject(Long id) {
        AppUser user = get(id);
        if (!user.isPendingApproval()) {
            throw new BusinessException("Yalnızca onay bekleyen başvurular reddedilebilir.");
        }
        deleteWithRelations(user);
        return user;
    }

    /* ── Yönetici işlemleri ───────────────────────────────── */

    @Transactional
    public AppUser save(UserForm form, AppUser currentAdmin) {
        checkUnique(form.getUsername(), form.getEmail(), form.getId());
        if (form.getRole() == Role.VET && form.getClinicId() == null) {
            throw new BusinessException("clinicId", "Veteriner hekim için klinik seçimi zorunludur.");
        }

        AppUser user;
        if (form.isNew()) {
            if (isBlank(form.getPassword()) || form.getPassword().length() < 6) {
                throw new BusinessException("password", "Yeni kullanıcı için en az 6 karakterlik şifre zorunludur.");
            }
            user = new AppUser();
        } else {
            user = get(form.getId());
            if (user.getId().equals(currentAdmin.getId()) && form.getRole() != Role.ADMIN) {
                throw new BusinessException("role", "Kendi yönetici rolünüzü kaldıramazsınız.");
            }
            if (!isBlank(form.getPassword()) && form.getPassword().length() < 6) {
                throw new BusinessException("password", "Şifre en az 6 karakter olmalıdır.");
            }
        }

        user.setUsername(form.getUsername().trim());
        user.setFullName(form.getFullName().trim());
        user.setEmail(blankToNull(form.getEmail()));
        user.setPhone(blankToNull(form.getPhone()));
        user.setRole(form.getRole());
        if (form.getRole() == Role.VET && form.getClinicId() != null) {
            user.setClinic(clinicRepository.findById(form.getClinicId())
                    .orElseThrow(() -> new BusinessException("clinicId", "Seçilen klinik bulunamadı.")));
        } else {
            user.setClinic(null);
        }
        if (!isBlank(form.getPassword())) {
            user.setPassword(passwordEncoder.encode(form.getPassword()));
        }
        return userRepository.save(user);
    }

    @Transactional
    public void setLocked(Long id, boolean locked, AppUser currentAdmin) {
        AppUser user = get(id);
        if (user.getId().equals(currentAdmin.getId())) {
            throw new BusinessException("Kendi hesabınızı kilitleyemezsiniz.");
        }
        user.setLocked(locked);
        /* Kilitlenen hekimin bekleyen randevuları iptal edilir, sahiplerine e-posta gider. */
        if (locked && user.isVet()) {
            cancellationService.cancelPendingForVet(user, user.getFullName() + " şu anda randevu kabul etmemektedir");
        }
    }

    /** Yönetici başka bir kullanıcıyı siler (kendi hesabını silemez). */
    @Transactional
    public AppUser deleteByAdmin(Long id, AppUser currentAdmin) {
        AppUser user = get(id);
        if (user.getId().equals(currentAdmin.getId())) {
            throw new BusinessException("Kendi hesabınızı silemezsiniz.");
        }
        deleteWithRelations(user);
        return user;
    }

    /** Hayvan sahibi / veteriner kendi hesabını siler. */
    @Transactional
    public void deleteOwnAccount(AppUser user) {
        if (user.isAdmin()) {
            throw new BusinessException("Yönetici hesabı bu ekrandan silinemez.");
        }
        deleteWithRelations(userRepository.findById(user.getId()).orElseThrow());
    }

    /**
     * Hesap silme kuralları (app.js deleteOwner / deleteVet):
     * - Hayvan sahibi: tüm hayvanları ve hayvanlara bağlı aşı/muayene/kilo/randevu kayıtları silinir.
     * - Veteriner: bekleyen (onaylı) randevuları iptal edilir ve sahiplerine e-posta gider; tüm randevu
     *   ve muayeneler geçmiş kaydı olarak kalır (hekim adı korunur, hesap bağlantısı kaldırılır).
     */
    private void deleteWithRelations(AppUser user) {
        if (user.isOwner()) {
            petRepository.deleteAll(petRepository.findByOwnerOrderByNameAsc(user));
        }
        if (user.isVet()) {
            cancellationService.cancelPendingForVet(user, user.getFullName() + " artık sistemde hizmet vermemektedir");
            for (Appointment a : appointmentRepository.findByVet(user)) {
                a.setVet(null);
            }
            for (Exam e : examRepository.findByVet(user)) {
                e.setVet(null);
            }
        }
        tokenRepository.deleteByUser(user);
        userRepository.delete(user);
    }

    /**
     * Oturumdaki kullanıcının kendi şifresini değiştirmesi (tüm roller):
     * mevcut şifre doğrulanır, yeni şifre iki kez aynı girilmeli ve eskisinden farklı olmalıdır.
     */
    @Transactional
    public void changePassword(Long userId, ChangePasswordForm form) {
        AppUser user = get(userId);
        if (!passwordEncoder.matches(form.getCurrentPassword(), user.getPassword())) {
            throw new BusinessException("currentPassword", "Mevcut şifreniz hatalı.");
        }
        if (!form.getNewPassword().equals(form.getConfirmPassword())) {
            throw new BusinessException("confirmPassword", "Yeni şifreler birbiriyle eşleşmiyor.");
        }
        if (passwordEncoder.matches(form.getNewPassword(), user.getPassword())) {
            throw new BusinessException("newPassword", "Yeni şifre mevcut şifrenizden farklı olmalıdır.");
        }
        user.setPassword(passwordEncoder.encode(form.getNewPassword()));
    }

    /* ── Yardımcılar ──────────────────────────────────────── */

    private void checkUnique(String username, String email, Long id) {
        boolean usernameTaken = id == null
                ? userRepository.existsByUsernameIgnoreCase(username.trim())
                : userRepository.existsByUsernameIgnoreCaseAndIdNot(username.trim(), id);
        if (usernameTaken) {
            throw new BusinessException("username", "Bu kullanıcı adı zaten kullanılıyor.");
        }
        if (!isBlank(email)) {
            boolean emailTaken = id == null
                    ? userRepository.existsByEmailIgnoreCase(email.trim())
                    : userRepository.existsByEmailIgnoreCaseAndIdNot(email.trim(), id);
            if (emailTaken) {
                throw new BusinessException("email", "Bu e-posta adresi zaten kayıtlı.");
            }
        }
    }

    static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    static String blankToNull(String s) {
        return isBlank(s) ? null : s.trim();
    }
}
