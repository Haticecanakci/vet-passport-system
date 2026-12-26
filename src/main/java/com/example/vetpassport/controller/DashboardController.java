package com.example.vetpassport.controller;

import com.example.vetpassport.entity.*;
import com.example.vetpassport.service.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Comparator;
import java.util.List;

/** Rol bazlı kontrol paneli ve hesap silme. */
@Controller
public class DashboardController {

    private final CurrentUserService currentUserService;
    private final UserService userService;
    private final PetService petService;
    private final AppointmentService appointmentService;
    private final ExamService examService;
    private final ClinicService clinicService;

    public DashboardController(CurrentUserService currentUserService, UserService userService,
                               PetService petService, AppointmentService appointmentService,
                               ExamService examService, ClinicService clinicService) {
        this.currentUserService = currentUserService;
        this.userService = userService;
        this.petService = petService;
        this.appointmentService = appointmentService;
        this.examService = examService;
        this.clinicService = clinicService;
    }

    @GetMapping("/dashboard")
    public String dashboard(@RequestParam(required = false) String q, Model model) {
        AppUser me = currentUserService.get();
        return switch (me.getRole()) {
            case ADMIN -> adminDashboard(model);
            case VET -> vetDashboard(me, q, model);
            case OWNER -> ownerDashboard(me, model);
        };
    }

    private String ownerDashboard(AppUser me, Model model) {
        List<Pet> pets = petService.listFor(me);
        List<Vaccine> vaccines = pets.stream().flatMap(p -> p.getVaccines().stream()).toList();
        /* Önce gecikmiş, sonra yaklaşan, en son tamamlanan aşılar; kendi içinde tarih sırası */
        List<Vaccine> vaccineTable = vaccines.stream()
                .sorted(Comparator.comparingInt((Vaccine v) -> v.isOverdue() ? 0 : v.isUpcoming() ? 1 : 2)
                        .thenComparing(Vaccine::getScheduledDate))
                .limit(8)
                .toList();

        model.addAttribute("pets", pets);
        model.addAttribute("vaccineTable", vaccineTable);
        model.addAttribute("overdueCount", vaccines.stream().filter(Vaccine::isOverdue).count());
        model.addAttribute("upcomingCount", vaccines.stream().filter(Vaccine::isUpcoming).count());
        model.addAttribute("appointments", appointmentService.upcomingForOwner(me));
        return "pets/dashboard";
    }

    private String vetDashboard(AppUser me, String q, Model model) {
        model.addAttribute("queue", appointmentService.queueForVet(me));
        model.addAttribute("examCount", examService.countByVet(me));
        model.addAttribute("prescriptionCount", examService.countPrescriptionsByVet(me));
        /* İstatistikler ve son muayeneler yalnızca hekimin hastaları (klinik bazlı) üzerinden */
        List<Pet> patients = petService.listFor(me);
        model.addAttribute("pendingVaccineCount", patients.stream()
                .flatMap(p -> p.getVaccines().stream()).filter(v -> v.getAdministeredDate() == null).count());
        model.addAttribute("recentExams", patients.stream()
                .flatMap(p -> p.getExams().stream())
                .sorted(Comparator.comparing(Exam::getDate).thenComparing(Exam::getId).reversed())
                .limit(3)
                .toList());
        model.addAttribute("clinic", me.getClinic() != null ? clinicService.get(me.getClinic().getId()) : null);
        model.addAttribute("q", q);
        if (q != null) {
            /* Tam çip / pasaport eşleşmesi; bulunan hayvana bu oturumda erişim açılır */
            model.addAttribute("searchResults", petService.findByChipForVet(q).stream().toList());
        }
        return "vet/dashboard";
    }

    private String adminDashboard(Model model) {
        model.addAttribute("userCount", userService.count());
        model.addAttribute("ownerCount", userService.countByRole(Role.OWNER));
        model.addAttribute("vetCount", userService.countByRole(Role.VET));
        model.addAttribute("adminCount", userService.countByRole(Role.ADMIN));
        model.addAttribute("lockedCount", userService.countLocked());
        model.addAttribute("pendingCount", userService.countPendingApproval());
        model.addAttribute("petCount", petService.count());
        model.addAttribute("clinicCount", clinicService.count());
        model.addAttribute("appointmentCount", appointmentService.count());
        model.addAttribute("confirmedCount", appointmentService.countByStatus(AppointmentStatus.CONFIRMED));
        model.addAttribute("clinics", clinicService.all());
        return "admin/dashboard";
    }

    /** Hayvan sahibi / veteriner kendi hesabını siler ve oturumu kapatılır. */
    @PostMapping("/account/delete")
    public String deleteAccount(HttpServletRequest request, HttpServletResponse response, RedirectAttributes ra) {
        AppUser me = currentUserService.get();
        try {
            userService.deleteOwnAccount(me);
        } catch (BusinessException e) {
            Flash.error(ra, e.getMessage());
            return "redirect:/dashboard";
        }
        new SecurityContextLogoutHandler().logout(request, response,
                SecurityContextHolder.getContext().getAuthentication());
        return "redirect:/login?deleted";
    }
}
