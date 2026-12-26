package com.example.vetpassport.controller;

import com.example.vetpassport.dto.ExamForm;
import com.example.vetpassport.dto.MedicineForm;
import com.example.vetpassport.entity.*;
import com.example.vetpassport.service.*;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** Veteriner ekranları: muayene + reçete, aşı uygulama ve nöbet durumu. */
@Controller
@RequestMapping("/vet")
public class VetController {

    private static final DateTimeFormatter TR_DATE = DateTimeFormatter.ofPattern("dd MMMM yyyy", Locale.forLanguageTag("tr-TR"));

    private final PetService petService;
    private final ExamService examService;
    private final AppointmentService appointmentService;
    private final ClinicService clinicService;
    private final CurrentUserService currentUserService;

    public VetController(PetService petService, ExamService examService, AppointmentService appointmentService,
                         ClinicService clinicService, CurrentUserService currentUserService) {
        this.petService = petService;
        this.examService = examService;
        this.appointmentService = appointmentService;
        this.clinicService = clinicService;
        this.currentUserService = currentUserService;
    }

    /** Çip okutma / numara girme: tam eşleşen hayvanın muayene sayfası açılır (oturum boyunca erişim). */
    @GetMapping("/find")
    public String findByChip(@RequestParam(required = false) String chip) {
        return petService.findByChipForVet(chip)
                .map(p -> "redirect:/vet/exam?petId=" + p.getId())
                /* Bulunamazsa panelde "kayıt bulunamadı" kartı gösterilir */
                .orElseGet(() -> "redirect:" + UriComponentsBuilder.fromPath("/dashboard")
                        .queryParam("q", chip == null ? "" : chip.trim()).build().encode().toUriString());
    }

    @GetMapping("/exam")
    public String examPage(@RequestParam(required = false) Long petId,
                           @RequestParam(required = false) Long appointmentId,
                           Model model, RedirectAttributes ra) {
        AppUser me = currentUserService.get();
        List<Pet> pets = petService.listFor(me);
        if (pets.isEmpty() && petId == null && appointmentId == null) {
            Flash.info(ra, "Henüz kliniğinize kayıtlı hasta yok. Hayvanın çip veya pasaport numarasını "
                    + "\"Hızlı Hasta & Çip Arama\" kutusuna girerek muayene başlatabilirsiniz.");
            return "redirect:/dashboard";
        }

        Appointment apt = null;
        if (appointmentId != null) {
            apt = appointmentService.get(appointmentId);
            petId = apt.getPet().getId();
        }
        Pet pet = petId != null ? petService.getAccessible(petId, me) : pets.get(0);
        /* "Muayeneye Al" ile bilerek seçilen onaylı randevu (ileri tarihli olsa bile) kullanılır.
           Randevu seçilmediyse yalnızca hayvanın BUGÜNKÜ onaylı randevusu otomatik bağlanır. */
        if (apt == null || !apt.isConfirmed()) {
            apt = appointmentService.confirmedForPet(pet).stream()
                    .filter(Appointment::isToday)
                    .findFirst().orElse(null);
        }

        ExamForm form = new ExamForm();
        form.setPetId(pet.getId());
        form.setAppointmentId(apt != null ? apt.getId() : null);
        form.setWeight(pet.getLatestWeight());
        form.getMedicines().add(new MedicineForm("Surolan Kulak Damlası", "5 damla", "Kulağa Damla", "Günde 2 kez", "7 gün"));
        model.addAttribute("examForm", form);
        return prepareExamPage(model, pet, apt, pets);
    }

    @PostMapping("/exam")
    public String saveExam(@Valid @ModelAttribute("examForm") ExamForm form, BindingResult br,
                           Model model, RedirectAttributes ra) {
        AppUser me = currentUserService.get();
        if (!br.hasErrors()) {
            try {
                Exam exam = examService.completeExam(form, me);
                Flash.success(ra, "🩺 " + exam.getPet().getName() + " için muayene kaydedildi"
                        + (exam.getPrescriptionItems().isEmpty() ? "." : " + reçete eklendi."));
                return "redirect:/pets/" + exam.getPet().getId() + "?tab=exams";
            } catch (BusinessException e) {
                FormErrors.reject(br, e);
            }
        }
        if (form.getPetId() == null) {
            return "redirect:/vet/exam";
        }
        Pet pet = petService.getAccessible(form.getPetId(), me);
        Appointment apt = form.getAppointmentId() != null ? appointmentService.get(form.getAppointmentId()) : null;
        return prepareExamPage(model, pet, apt, petService.listFor(me));
    }

    @PostMapping("/vaccines/{id}/apply")
    public String applyVaccine(@PathVariable Long id,
                               @RequestParam(required = false) String batchNo,
                               @RequestParam Long petId,
                               @RequestParam(required = false) Long appointmentId,
                               RedirectAttributes ra) {
        try {
            Vaccine rapel = examService.completeVaccine(id, batchNo, currentUserService.get());
            Flash.success(ra, "💉 Aşı tamamlandı. Sonraki rapel: " + rapel.getScheduledDate().format(TR_DATE));
        } catch (BusinessException e) {
            Flash.error(ra, e.getMessage());
        }
        return "redirect:" + UriComponentsBuilder.fromPath("/vet/exam")
                .queryParam("petId", petId)
                .queryParamIfPresent("appointmentId", Optional.ofNullable(appointmentId))
                .toUriString();
    }

    @PostMapping("/clinic/duty")
    public String toggleDuty(RedirectAttributes ra) {
        try {
            Clinic c = clinicService.toggleDuty(currentUserService.get());
            if (c.isOnDuty()) {
                Flash.success(ra, "🟢 " + c.getName() + " nöbetçi olarak işaretlendi.");
            } else {
                Flash.info(ra, "⚪ " + c.getName() + " nöbetten çıkarıldı.");
            }
        } catch (BusinessException e) {
            Flash.error(ra, e.getMessage());
        }
        return "redirect:/dashboard";
    }

    private String prepareExamPage(Model model, Pet pet, Appointment apt, List<Pet> pets) {
        LocalDate today = LocalDate.now();
        /* Bekleyen aşılar + bugün uygulananlar ("Uygulandı ✓" olarak kilitli gösterilir) */
        List<Vaccine> vaccines = pet.getVaccines().stream()
                .filter(v -> !v.isDone() || today.equals(v.getAdministeredDate()))
                .toList();
        Map<Long, String> applyable = new HashMap<>();
        vaccines.forEach(v -> applyable.put(v.getId(), ExamService.canApply(v) ? "yes" : "no"));

        /* Hasta seçicide randevu notu için: hayvan → bugünkü ilk onaylı randevu */
        Map<Long, Appointment> petApt = new HashMap<>();
        for (Appointment a : appointmentService.allConfirmed()) {
            if (a.isToday()) {
                petApt.putIfAbsent(a.getPet().getId(), a);
            }
        }

        model.addAttribute("pet", pet);
        model.addAttribute("pets", pets);
        model.addAttribute("activeAppointment", apt != null && apt.isConfirmed() ? apt : null);
        model.addAttribute("petAppointments", petApt);
        model.addAttribute("vaccines", vaccines);
        model.addAttribute("applyable", applyable);
        model.addAttribute("applyWindowDays", ExamService.VACCINE_APPLY_WINDOW_DAYS);
        model.addAttribute("routes", List.of("Ağızdan (Oral)", "Kulağa Damla", "Göze Damla", "Enjeksiyon IM/SC", "Deriye Haricen"));
        return "vet/exam";
    }
}
