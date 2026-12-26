package com.example.vetpassport.service;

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
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, ClinicRepository clinicRepository,
                       PetRepository petRepository, AppointmentRepository appointmentRepository,
                       ExamRepository examRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.clinicRepository = clinicRepository;
        this.petRepository = petRepository;
        this.appointmentRepository = appointmentRepository;
        this.examRepository = examRepository;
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

    /** Filtre: q = ad/kullanıcı adı/e-posta, role, status = ACTIVE | LOCKED. */
    public List<AppUser> search(String q, Role role, String status) {
        Boolean locked = null;
        if ("ACTIVE".equals(status)) locked = false;
        if ("LOCKED".equals(status)) locked = true;
        return userRepository.search(blankToNull(q), role, locked);
    }

    public List<AppUser> owners() {
        return userRepository.findByRoleOrderByFullNameAsc(Role.OWNER);
    }

    public List<AppUser> vets() {
        return userRepository.findByRoleOrderByFullNameAsc(Role.VET);
    }

    public List<AppUser> vetsOfClinic(Clinic clinic) {
        return userRepository.findByRoleAndClinicOrderByFullNameAsc(Role.VET, clinic);
    }

    public long count() { return userRepository.count(); }
    public long countByRole(Role role) { return userRepository.countByRole(role); }
    public long countLocked() { return userRepository.countByLockedTrue(); }

    /* ── Kayıt (giriş sayfası) ────────────────────────────── */

    @Transactional
    public AppUser register(RegisterForm form) {
        if (form.getRole() == Role.ADMIN) {
            throw new BusinessException("role", "Yönetici hesabı kayıt formundan oluşturulamaz.");
        }
        checkUnique(form.getUsername(), form.getEmail(), null);
        AppUser user = new AppUser(form.getUsername().trim(), passwordEncoder.encode(form.getPassword()),
                form.getFullName().trim(), form.getEmail().trim(), form.getPhone().trim(), form.getRole());
        return userRepository.save(user);
    }

    /* ── Yönetici işlemleri ───────────────────────────────── */

    @Transactional
    public AppUser save(UserForm form, AppUser currentAdmin) {
        checkUnique(form.getUsername(), form.getEmail(), form.getId());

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
     * - Veteriner: bekleyen (tamamlanmamış) randevuları silinir; tamamlanmış randevu ve muayeneler
     *   geçmiş kaydı olarak kalır (hekim adı korunur, hesap bağlantısı kaldırılır).
     */
    private void deleteWithRelations(AppUser user) {
        if (user.isOwner()) {
            petRepository.deleteAll(petRepository.findByOwnerOrderByNameAsc(user));
        }
        if (user.isVet()) {
            for (Appointment a : appointmentRepository.findByVet(user)) {
                if (a.isCompleted()) {
                    a.setVet(null);
                } else {
                    a.getPet().getAppointments().remove(a);
                    appointmentRepository.delete(a);
                }
            }
            for (Exam e : examRepository.findByVet(user)) {
                e.setVet(null);
            }
        }
        userRepository.delete(user);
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
