package com.example.vetpassport.controller;

import com.example.vetpassport.dto.RegisterForm;
import com.example.vetpassport.service.BusinessException;
import com.example.vetpassport.service.CurrentUserService;
import com.example.vetpassport.service.UserService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Giriş ve kayıt. Girişin kendisi (POST /login) Spring Security tarafından yapılır. */
@Controller
public class AuthController {

    private final UserService userService;
    private final CurrentUserService currentUserService;

    public AuthController(UserService userService, CurrentUserService currentUserService) {
        this.userService = userService;
        this.currentUserService = currentUserService;
    }

    @GetMapping("/login")
    public String login(Model model) {
        if (currentUserService.find().isPresent()) {
            return "redirect:/dashboard";
        }
        if (!model.containsAttribute("registerForm")) {
            model.addAttribute("registerForm", new RegisterForm());
        }
        model.addAttribute("activeTab", "login");
        return "auth/login";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("registerForm") RegisterForm form, BindingResult br,
                           Model model, RedirectAttributes ra) {
        if (!br.hasErrors()) {
            try {
                userService.register(form);
                Flash.success(ra, "Hoş geldiniz " + form.getFullName() + "! Hesabınız oluşturuldu, şimdi giriş yapabilirsiniz.");
                ra.addFlashAttribute("registeredUsername", form.getUsername());
                return "redirect:/login";
            } catch (BusinessException e) {
                FormErrors.reject(br, e);
            }
        }
        model.addAttribute("activeTab", "register");
        return "auth/login";
    }
}
