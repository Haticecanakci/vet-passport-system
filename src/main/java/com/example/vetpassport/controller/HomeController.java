package com.example.vetpassport.controller;

import com.example.vetpassport.service.ClinicService;
import com.example.vetpassport.service.PetService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** Girişsiz erişilen sayfalar: ana sayfa (klinik rehberi) ve acil durum kartı. */
@Controller
public class HomeController {

    private final ClinicService clinicService;
    private final PetService petService;

    public HomeController(ClinicService clinicService, PetService petService) {
        this.clinicService = clinicService;
        this.petService = petService;
    }

    @GetMapping("/")
    public String index(@RequestParam(required = false) String city,
                        @RequestParam(required = false) String district,
                        @RequestParam(defaultValue = "false") boolean onlyDuty,
                        Model model) {
        model.addAttribute("clinics", clinicService.search(city, district, onlyDuty));
        model.addAttribute("cities", clinicService.cities());
        model.addAttribute("districts", clinicService.districts());
        model.addAttribute("city", city);
        model.addAttribute("district", district);
        model.addAttribute("onlyDuty", onlyDuty);
        return "public/index";
    }

    @GetMapping("/emergency")
    public String emergency(@RequestParam(required = false) String chip, Model model) {
        model.addAttribute("query", chip);
        model.addAttribute("pet", petService.findForEmergency(chip).orElse(null));
        model.addAttribute("dutyClinics", clinicService.onDuty());
        return "public/emergency";
    }
}
