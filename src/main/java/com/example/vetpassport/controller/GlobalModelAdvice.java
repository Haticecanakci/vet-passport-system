package com.example.vetpassport.controller;

import com.example.vetpassport.entity.AppUser;
import com.example.vetpassport.service.CurrentUserService;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** Tüm sayfalara oturumdaki kullanıcıyı (navbar için) ekler. */
@ControllerAdvice
public class GlobalModelAdvice {

    private final CurrentUserService currentUserService;

    public GlobalModelAdvice(CurrentUserService currentUserService) {
        this.currentUserService = currentUserService;
    }

    @ModelAttribute("currentUser")
    public AppUser currentUser() {
        return currentUserService.find().orElse(null);
    }
}
