package com.example.vetpassport.controller;

import com.example.vetpassport.dto.ClinicForm;
import com.example.vetpassport.dto.UserForm;
import com.example.vetpassport.entity.AppUser;
import com.example.vetpassport.entity.Clinic;
import com.example.vetpassport.entity.Role;
import com.example.vetpassport.service.*;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Yönetici paneli: kullanıcı ve klinik yönetimi (CRUD + kilitleme). */
@Controller
@RequestMapping("/admin")
public class AdminController {

    private final UserService userService;
    private final ClinicService clinicService;
    private final CurrentUserService currentUserService;

    public AdminController(UserService userService, ClinicService clinicService, CurrentUserService currentUserService) {
        this.userService = userService;
        this.clinicService = clinicService;
        this.currentUserService = currentUserService;
    }

    /* ── Kullanıcılar ─────────────────────────────────────── */

    @GetMapping("/users")
    public String users(@RequestParam(required = false) String q,
                        @RequestParam(required = false) Role role,
                        @RequestParam(required = false) String status,
                        Model model) {
        model.addAttribute("users", userService.search(q, role, status));
        model.addAttribute("roles", Role.values());
        model.addAttribute("q", q);
        model.addAttribute("role", role);
        model.addAttribute("status", status);
        return "admin/users";
    }

    @GetMapping("/users/new")
    public String newUser(Model model) {
        model.addAttribute("userForm", new UserForm());
        return prepareUserForm(model);
    }

    @GetMapping("/users/{id}/edit")
    public String editUser(@PathVariable Long id, Model model) {
        model.addAttribute("userForm", UserForm.from(userService.get(id)));
        return prepareUserForm(model);
    }

    @PostMapping("/users")
    public String saveUser(@Valid @ModelAttribute("userForm") UserForm form, BindingResult br,
                           Model model, RedirectAttributes ra) {
        if (!br.hasErrors()) {
            try {
                boolean isNew = form.isNew();
                AppUser saved = userService.save(form, currentUserService.get());
                Flash.success(ra, saved.getFullName() + (isNew ? " kullanıcısı eklendi." : " kullanıcısı güncellendi."));
                return "redirect:/admin/users";
            } catch (BusinessException e) {
                FormErrors.reject(br, e);
            }
        }
        return prepareUserForm(model);
    }

    @PostMapping("/users/{id}/lock")
    public String lock(@PathVariable Long id, RedirectAttributes ra) {
        return setLocked(id, true, ra);
    }

    @PostMapping("/users/{id}/unlock")
    public String unlock(@PathVariable Long id, RedirectAttributes ra) {
        return setLocked(id, false, ra);
    }

    @PostMapping("/users/{id}/delete")
    public String deleteUser(@PathVariable Long id, RedirectAttributes ra) {
        try {
            AppUser deleted = userService.deleteByAdmin(id, currentUserService.get());
            Flash.info(ra, deleted.getFullName() + " kullanıcısı silindi.");
        } catch (BusinessException e) {
            Flash.error(ra, e.getMessage());
        }
        return "redirect:/admin/users";
    }

    private String setLocked(Long id, boolean locked, RedirectAttributes ra) {
        try {
            userService.setLocked(id, locked, currentUserService.get());
            AppUser u = userService.get(id);
            Flash.success(ra, u.getFullName() + (locked ? " hesabı kilitlendi; artık giriş yapamaz." : " hesabının kilidi açıldı."));
        } catch (BusinessException e) {
            Flash.error(ra, e.getMessage());
        }
        return "redirect:/admin/users";
    }

    private String prepareUserForm(Model model) {
        model.addAttribute("roles", Role.values());
        model.addAttribute("clinics", clinicService.all());
        return "admin/user-form";
    }

    /* ── Klinikler ────────────────────────────────────────── */

    @GetMapping("/clinics")
    public String clinics(Model model) {
        model.addAttribute("clinics", clinicService.all());
        return "admin/clinics";
    }

    @GetMapping("/clinics/new")
    public String newClinic(Model model) {
        model.addAttribute("clinicForm", new ClinicForm());
        return "admin/clinic-form";
    }

    @GetMapping("/clinics/{id}/edit")
    public String editClinic(@PathVariable Long id, Model model) {
        model.addAttribute("clinicForm", ClinicForm.from(clinicService.get(id)));
        return "admin/clinic-form";
    }

    @PostMapping("/clinics")
    public String saveClinic(@Valid @ModelAttribute("clinicForm") ClinicForm form, BindingResult br,
                             RedirectAttributes ra) {
        if (br.hasErrors()) {
            return "admin/clinic-form";
        }
        boolean isNew = form.isNew();
        Clinic c = clinicService.save(form);
        Flash.success(ra, c.getName() + (isNew ? " eklendi." : " güncellendi."));
        return "redirect:/admin/clinics";
    }

    @PostMapping("/clinics/{id}/delete")
    public String deleteClinic(@PathVariable Long id, RedirectAttributes ra) {
        try {
            Clinic c = clinicService.delete(id);
            Flash.info(ra, c.getName() + " silindi.");
        } catch (BusinessException e) {
            Flash.error(ra, e.getMessage());
        }
        return "redirect:/admin/clinics";
    }
}
