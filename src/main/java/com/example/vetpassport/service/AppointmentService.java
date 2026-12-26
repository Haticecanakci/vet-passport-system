package com.example.vetpassport.service;

import com.example.vetpassport.dto.AppointmentForm;
import com.example.vetpassport.entity.*;
import com.example.vetpassport.repository.AppointmentRepository;
import com.example.vetpassport.repository.ClinicRepository;
import com.example.vetpassport.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class AppointmentService {

    /** Randevu formundaki işlem türleri. */
    public static final List<String> REASONS = List.of(
            "Genel Muayene & Check-up", "Aşı & Parazit Uygulaması", "Kontrol & Pansuman", "Acil Durum Müdahalesi");

    private final AppointmentRepository appointmentRepository;
    private final ClinicRepository clinicRepository;
    private final UserRepository userRepository;
    private final PetService petService;

    public AppointmentService(AppointmentRepository appointmentRepository, ClinicRepository clinicRepository,
                              UserRepository userRepository, PetService petService) {
        this.appointmentRepository = appointmentRepository;
        this.clinicRepository = clinicRepository;
        this.userRepository = userRepository;
        this.petService = petService;
    }

    /** Saat dilimi: "HH:mm" ve müsaitlik bilgisi. */
    public record Slot(String time, boolean available) {
    }

    /* ── Saat dilimleri ───────────────────────────────────── */

    /** 08:00 – 18:30 arası 30 dakikalık dilimler (app.js buildSlotList). */
    public static List<LocalTime> allSlots() {
        List<LocalTime> slots = new ArrayList<>();
        for (int h = 8; h < 19; h++) {
            slots.add(LocalTime.of(h, 0));
            slots.add(LocalTime.of(h, 30));
        }
        return slots;
    }

    /** Hekimin o günkü dolu saatlerini işaretleyerek dilim listesini döndürür. */
    public List<Slot> buildSlotList(AppUser vet, LocalDate date) {
        Set<LocalTime> booked = vet == null || date == null ? Set.of()
                : appointmentRepository.findByVetAndDateAndStatusNot(vet, date, AppointmentStatus.CANCELLED)
                .stream().map(Appointment::getTime).collect(Collectors.toSet());
        LocalDateTime now = LocalDateTime.now();
        return allSlots().stream()
                .map(t -> new Slot(t.toString(),
                        !booked.contains(t) && (date == null || date.atTime(t).isAfter(now))))
                .toList();
    }

    /* ── Sorgular ─────────────────────────────────────────── */

    public Appointment get(Long id) {
        return appointmentRepository.findById(id).orElseThrow(() -> new NotFoundException("Randevu bulunamadı."));
    }

    /** Filtreli liste (tarih, durum, hekim). Hayvan sahibi yalnızca kendi hayvanlarının randevularını görür. */
    public List<Appointment> search(AppUser user, LocalDate date, AppointmentStatus status, Long vetId) {
        Long ownerId = user.isOwner() ? user.getId() : null;
        Long clinicId = null;
        if (user.isVet()) {
            /* Veteriner yalnızca kendi kliniğinin randevularını görür (klinik bazlı ortak görünüm) */
            if (user.getClinic() == null) return List.of();
            clinicId = user.getClinic().getId();
        }
        return appointmentRepository.search(ownerId, date, status, vetId, clinicId);
    }

    public List<Appointment> upcomingForOwner(AppUser owner) {
        return appointmentRepository.findByPetOwnerAndStatusAndDateGreaterThanEqualOrderByDateAscTimeAsc(
                owner, AppointmentStatus.CONFIRMED, LocalDate.now());
    }

    /** Veterinerin bekleyen hasta kuyruğu: bugün ve sonrası onaylı randevuları. */
    public List<Appointment> queueForVet(AppUser vet) {
        return appointmentRepository.findByVetAndStatusAndDateGreaterThanEqualOrderByDateAscTimeAsc(
                vet, AppointmentStatus.CONFIRMED, LocalDate.now());
    }

    public List<Appointment> confirmedForPet(Pet pet) {
        return appointmentRepository.findByPetAndStatusOrderByDateAscTimeAsc(pet, AppointmentStatus.CONFIRMED);
    }

    public List<Appointment> allConfirmed() {
        return appointmentRepository.findByStatusOrderByDateAscTimeAsc(AppointmentStatus.CONFIRMED);
    }

    public long count() { return appointmentRepository.count(); }
    public long countByStatus(AppointmentStatus s) { return appointmentRepository.countByStatus(s); }

    /* ── İşlemler ─────────────────────────────────────────── */

    /**
     * Randevu oluşturur (app.js bookAppointment).
     * Aynı hekime aynı gün ve saatte ikinci randevu verilmez.
     */
    @Transactional
    public Appointment book(AppointmentForm form, AppUser currentUser) {
        Pet pet = petService.getAccessible(form.getPetId(), currentUser);
        Clinic clinic = clinicRepository.findById(form.getClinicId())
                .orElseThrow(() -> new BusinessException("clinicId", "Seçilen klinik bulunamadı."));
        AppUser vet = userRepository.findById(form.getVetId())
                .filter(AppUser::isVet)
                .orElseThrow(() -> new BusinessException("vetId", "Seçilen veteriner hekim bulunamadı."));
        if (vet.getClinic() == null || !vet.getClinic().getId().equals(clinic.getId())) {
            throw new BusinessException("vetId", "Seçilen hekim bu klinikte görev yapmıyor.");
        }
        if (vet.isLocked()) {
            throw new BusinessException("vetId", "Seçilen hekim şu anda randevu kabul etmiyor. Lütfen başka bir hekim seçiniz.");
        }

        LocalTime time = LocalTime.parse(form.getTime());
        if (!allSlots().contains(time)) {
            throw new BusinessException("time", "Seçilen saat, randevu saatleri dışında.");
        }
        if (!form.getDate().atTime(time).isAfter(LocalDateTime.now())) {
            throw new BusinessException("time", "Geçmiş bir saate randevu alınamaz.");
        }
        if (appointmentRepository.existsByVetAndDateAndTimeAndStatusNot(vet, form.getDate(), time,
                AppointmentStatus.CANCELLED)) {
            throw new BusinessException("time", form.getTime() + " saati " + vet.getFullName()
                    + " için dolu! Lütfen başka bir saat seçiniz.");
        }

        Appointment a = new Appointment();
        a.setPet(pet);
        a.setClinic(clinic);
        a.setVet(vet);
        a.setVetName(vet.getFullName());
        a.setDate(form.getDate());
        a.setTime(time);
        a.setReason(form.getReason());
        a.setStatus(AppointmentStatus.CONFIRMED);
        pet.getAppointments().add(a);
        return appointmentRepository.save(a);
    }

    /** İptal: hayvan sahibi kendi randevusunu, veteriner ve yönetici tüm randevuları iptal edebilir. */
    @Transactional
    public Appointment cancel(Long id, AppUser currentUser) {
        Appointment a = get(id);
        if (!petService.canView(a.getPet(), currentUser)) {
            throw new AccessDeniedException("Bu randevuyu iptal etme yetkiniz yok.");
        }
        if (!a.isConfirmed()) {
            throw new BusinessException("Yalnızca onaylı (bekleyen) randevular iptal edilebilir.");
        }
        a.setStatus(AppointmentStatus.CANCELLED);
        return a;
    }

    /** Kalıcı silme yalnızca yöneticiye açıktır. */
    @Transactional
    public void delete(Long id, AppUser currentUser) {
        if (!currentUser.isAdmin()) {
            throw new AccessDeniedException("Randevu silme yetkiniz yok.");
        }
        Appointment a = get(id);
        a.getPet().getAppointments().remove(a);
        appointmentRepository.delete(a);
    }
}
