package com.example.vetpassport.service;

import com.example.vetpassport.dto.ExamForm;
import com.example.vetpassport.dto.MedicineForm;
import com.example.vetpassport.entity.*;
import com.example.vetpassport.repository.AppointmentRepository;
import com.example.vetpassport.repository.ExamRepository;
import com.example.vetpassport.repository.VaccineRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Veteriner işlemleri: muayene + reçete kaydı ve aşı uygulama. */
@Service
@Transactional(readOnly = true)
public class ExamService {

    /** Aşı, planlanan tarihten en fazla bu kadar gün önce uygulanabilir. */
    public static final int VACCINE_APPLY_WINDOW_DAYS = 30;

    /** Uygulanan aşının bir sonraki dozu (rapel) için gün farkı. */
    public static final int RAPEL_INTERVAL_DAYS = 365;

    private static final String RAPEL_SUFFIX = "(Yıllık Rapel)";

    private final ExamRepository examRepository;
    private final VaccineRepository vaccineRepository;
    private final AppointmentRepository appointmentRepository;
    private final PetService petService;

    public ExamService(ExamRepository examRepository, VaccineRepository vaccineRepository,
                       AppointmentRepository appointmentRepository, PetService petService) {
        this.examRepository = examRepository;
        this.vaccineRepository = vaccineRepository;
        this.appointmentRepository = appointmentRepository;
        this.petService = petService;
    }

    public List<Exam> recent() {
        return examRepository.findTop3ByOrderByDateDescIdDesc();
    }

    public long countByVet(AppUser vet) { return examRepository.countByVet(vet); }
    public long countPrescriptionsByVet(AppUser vet) { return examRepository.countPrescriptionsByVet(vet); }
    public long countPendingVaccines() { return vaccineRepository.countByAdministeredDateIsNull(); }

    /** Aşı bugün uygulanabilir mi? (gecikmiş / vadesi gelmiş / 30 gün içinde yaklaşan) */
    public static boolean canApply(Vaccine v) {
        return !v.isDone() && v.getDaysUntil() <= VACCINE_APPLY_WINDOW_DAYS;
    }

    /**
     * Muayene kaydı (app.js completeExam):
     * - Muayene bugünün tarihiyle kaydedilir
     * - Tartılan kilo, kilo geçmişine eklenir
     * - Doldurulan ilaç satırları reçete olarak kaydedilir
     * - Hekimin muayeneye aldığı randevu (ileri tarihli olsa bile, erken muayene) ya da
     *   randevu seçilmediyse hayvanın bugünkü onaylı randevusu "tamamlandı" yapılır
     */
    @Transactional
    public Exam completeExam(ExamForm form, AppUser vet) {
        Pet pet = petService.getAccessible(form.getPetId(), vet);
        LocalDate today = LocalDate.now();

        Exam exam = new Exam();
        exam.setPet(pet);
        exam.setVet(vet);
        exam.setVetName(vet.getFullName());
        exam.setDate(today);
        exam.setComplaint(form.getComplaint().trim());
        exam.setDiagnosis(form.getDiagnosis().trim());
        exam.setTreatment(UserService.blankToNull(form.getTreatment()));
        exam.setWeight(form.getWeight());
        exam.setPrescriptionNotes(UserService.blankToNull(form.getPrescriptionNotes()));

        for (MedicineForm m : form.getMedicines()) {
            if (m != null && m.isFilled()) {
                exam.addPrescriptionItem(new PrescriptionItem(m.getName().trim(), trim(m.getDose()),
                        trim(m.getRoute()), trim(m.getFrequency()), trim(m.getDuration())));
            }
        }
        pet.getExams().add(exam);

        pet.getWeights().add(new WeightRecord(pet, today, form.getWeight()));

        /* Hekimin "Muayeneye Al" ile bilerek seçtiği randevu, tarihi ileri olsa bile tamamlanır
           (erken muayene). Randevu seçilmediyse yalnızca hayvanın BUGÜNKÜ onaylı randevusu tamamlanır. */
        Optional<Appointment> related = Optional.empty();
        if (form.getAppointmentId() != null) {
            related = appointmentRepository.findById(form.getAppointmentId())
                    .filter(a -> a.getPet().getId().equals(pet.getId()) && a.isConfirmed());
        }
        if (related.isEmpty()) {
            related = appointmentRepository.findFirstByPetAndStatusAndDate(pet, AppointmentStatus.CONFIRMED, today);
        }
        related.ifPresent(a -> a.setStatus(AppointmentStatus.COMPLETED));

        return examRepository.save(exam);
    }

    /**
     * Aşı uygulama (app.js completeVaccine):
     * - Zaten uygulanmış aşı tekrar tamamlanmaz (mükerrer rapel oluşmaz)
     * - Vadesine 30 günden fazla olan aşı erken uygulanamaz
     * - Uygulama sonrası 1 yıl sonrasına otomatik rapel aşısı eklenir
     *
     * @return eklenen rapel aşısı
     */
    @Transactional
    public Vaccine completeVaccine(Long vaccineId, String batchNo, AppUser vet) {
        Vaccine v = vaccineRepository.findById(vaccineId)
                .orElseThrow(() -> new NotFoundException("Aşı kaydı bulunamadı."));
        petService.getAccessible(v.getPet().getId(), vet);

        if (v.isDone()) {
            throw new BusinessException("Bu aşı zaten uygulanmış.");
        }
        if (!canApply(v)) {
            throw new BusinessException("Bu aşının uygulama zamanı henüz gelmedi (planlanan tarihten en fazla "
                    + VACCINE_APPLY_WINDOW_DAYS + " gün önce uygulanabilir).");
        }

        LocalDate today = LocalDate.now();
        v.setAdministeredDate(today);
        v.setVetName(vet.getFullName());
        v.setBatchNo(UserService.isBlank(batchNo) ? "SERİ-" + today.getYear() : batchNo.trim());
        v.setNotes("Klinikte başarıyla uygulandı.");

        boolean alreadyRapel = v.getName().contains(RAPEL_SUFFIX) || v.getName().trim().equals("Yıllık Rapel");
        String nextName = alreadyRapel ? v.getName() : v.getName() + " " + RAPEL_SUFFIX;
        Vaccine rapel = new Vaccine(v.getPet(), nextName, today.plusDays(RAPEL_INTERVAL_DAYS),
                "Otomatik rapel – " + v.getName() + " tamamlandı");
        v.getPet().getVaccines().add(rapel);
        return vaccineRepository.save(rapel);
    }

    private static String trim(String s) {
        return s == null ? null : s.trim();
    }
}
