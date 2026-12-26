package com.example.vetpassport.controller;

import com.example.vetpassport.dto.AppointmentForm;
import com.example.vetpassport.entity.*;
import com.example.vetpassport.service.*;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.LocalDate;
import java.util.List;

/** Randevu oluşturma (çakışmasız saat seçimi) ve filtreli randevu listesi. */
@Controller
@RequestMapping("/appointments")
public class AppointmentController {

    private final AppointmentService appointmentService;
    private final PetService petService;
    private final ClinicService clinicService;
    private final UserService userService;
    private final CurrentUserService currentUserService;

    public AppointmentController(AppointmentService appointmentService, PetService petService,
                                 ClinicService clinicService, UserService userService,
                                 CurrentUserService currentUserService) {
        this.appointmentService = appointmentService;
        this.petService = petService;
        this.clinicService = clinicService;
        this.userService = userService;
        this.currentUserService = currentUserService;
    }

    @GetMapping
    public String page(@RequestParam(required = false) Long petId,
                       @RequestParam(required = false) Long clinicId,
                       @RequestParam(required = false) Long vetId,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                       @RequestParam(required = false) String reason,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fDate,
                       @RequestParam(required = false) AppointmentStatus fStatus,
                       @RequestParam(required = false) Long fVet,
                       @RequestParam(defaultValue = "false") boolean filtered,
                       Model model) {
        AppointmentForm form = new AppointmentForm();
        form.setPetId(petId);
        form.setClinicId(clinicId);
        form.setVetId(vetId);
        form.setDate(date != null ? date : LocalDate.now().plusDays(1));
        if (reason != null) {
            /* Panelden aşı adıyla gelindiyse "Aşı & Parazit" seçilir */
            form.setReason(AppointmentService.REASONS.contains(reason) ? reason : "Aşı & Parazit Uygulaması");
        }
        /* Filtre verilmemişse varsayılan görünüm: aktif / bekleyen randevular */
        if (!filtered && fStatus == null && fDate == null && fVet == null) {
            fStatus = AppointmentStatus.CONFIRMED;
        }
        model.addAttribute("appointmentForm", form);
        return preparePage(model, form, fDate, fStatus, fVet);
    }

    @PostMapping
    public String book(@Valid @ModelAttribute("appointmentForm") AppointmentForm form, BindingResult br,
                       Model model, RedirectAttributes ra) {
        if (!br.hasErrors()) {
            try {
                Appointment a = appointmentService.book(form, currentUserService.get());
                Flash.success(ra, "📅 Randevu alındı: " + a.getDate() + " " + a.getTime() + " – " + a.getVetName());
                return "redirect:" + UriComponentsBuilder.fromPath("/appointments")
                        .queryParam("petId", form.getPetId())
                        .queryParam("clinicId", form.getClinicId())
                        .queryParam("vetId", form.getVetId())
                        .queryParam("date", form.getDate())
                        .build().encode().toUriString();
            } catch (BusinessException e) {
                FormErrors.reject(br, e);
            }
        }
        return preparePage(model, form, null, AppointmentStatus.CONFIRMED, null);
    }

    @PostMapping("/{id}/cancel")
    public String cancel(@PathVariable Long id, RedirectAttributes ra) {
        try {
            appointmentService.cancel(id, currentUserService.get());
            Flash.info(ra, "Randevu iptal edildi.");
        } catch (BusinessException e) {
            Flash.error(ra, e.getMessage());
        }
        return "redirect:/appointments";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes ra) {
        appointmentService.delete(id, currentUserService.get());
        Flash.info(ra, "Randevu kaydı silindi.");
        return "redirect:/appointments?filtered=true";
    }

    /**
     * Form seçeneklerini (hayvan, klinik, hekim, saat dilimleri) ve filtreli listeyi modele ekler.
     * Klinik / hekim / tarih seçimi değiştiğinde sayfa bu seçimlerle yeniden yüklenir ve dolu saatler kilitlenir.
     */
    private String preparePage(Model model, AppointmentForm form, LocalDate fDate, AppointmentStatus fStatus, Long fVet) {
        AppUser me = currentUserService.get();

        List<Pet> pets = petService.listFor(me);
        if (form.getPetId() == null || pets.stream().noneMatch(p -> p.getId().equals(form.getPetId()))) {
            form.setPetId(pets.isEmpty() ? null : pets.get(0).getId());
        }

        List<Clinic> clinics = clinicService.all();
        Clinic clinic = clinics.stream().filter(c -> c.getId().equals(form.getClinicId())).findFirst()
                .orElse(clinics.isEmpty() ? null : clinics.get(0));
        form.setClinicId(clinic != null ? clinic.getId() : null);

        List<AppUser> vets = clinic != null ? userService.vetsOfClinic(clinic) : List.of();
        AppUser vet = vets.stream().filter(v -> v.getId().equals(form.getVetId())).findFirst()
                .orElse(vets.isEmpty() ? null : vets.get(0));
        form.setVetId(vet != null ? vet.getId() : null);

        model.addAttribute("pets", pets);
        model.addAttribute("clinics", clinics);
        model.addAttribute("vets", vets);
        model.addAttribute("slots", appointmentService.buildSlotList(vet, form.getDate()));
        model.addAttribute("reasons", AppointmentService.REASONS);
        model.addAttribute("minDate", LocalDate.now());

        model.addAttribute("appointments", appointmentService.search(me, fDate, fStatus, fVet));
        /* Hekim filtresi: veteriner yalnızca kendi kliniğinin hekimlerini görür */
        model.addAttribute("allVets", me.isVet()
                ? (me.getClinic() != null ? userService.vetsOfClinicAll(me.getClinic()) : List.of())
                : userService.vets());
        model.addAttribute("statuses", AppointmentStatus.values());
        model.addAttribute("fDate", fDate);
        model.addAttribute("fStatus", fStatus);
        model.addAttribute("fVet", fVet);
        return "appointments/list";
    }
}
