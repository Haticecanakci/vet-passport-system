package com.example.vetpassport.controller;

import com.example.vetpassport.dto.PetForm;
import com.example.vetpassport.entity.AppUser;
import com.example.vetpassport.entity.Pet;
import com.example.vetpassport.entity.WeightRecord;
import com.example.vetpassport.service.*;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.SecureRandom;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/** Evcil hayvan listeleme, kayıt, pasaport görüntüleme, düzenleme ve silme (vefat kaydı). */
@Controller
public class PetController {

    private static final DateTimeFormatter TR_DATE = DateTimeFormatter.ofPattern("dd MMMM yyyy", Locale.forLanguageTag("tr-TR"));
    private static final SecureRandom RANDOM = new SecureRandom();

    private final PetService petService;
    private final UserService userService;
    private final CurrentUserService currentUserService;

    public PetController(PetService petService, UserService userService, CurrentUserService currentUserService) {
        this.petService = petService;
        this.userService = userService;
        this.currentUserService = currentUserService;
    }

    /* ── Liste (filtreli) ─────────────────────────────────── */

    @GetMapping("/pets")
    public String list(@RequestParam(required = false) String name,
                       @RequestParam(required = false) String chip,
                       @RequestParam(required = false) String species,
                       Model model) {
        AppUser me = currentUserService.get();
        List<Pet> pets = petService.search(me, name, chip, species);
        model.addAttribute("pets", pets);
        model.addAttribute("speciesList", PetService.SPECIES);
        model.addAttribute("name", name);
        model.addAttribute("chip", chip);
        model.addAttribute("species", species);
        return "pets/list";
    }

    /** Navbar "Pasaport" bağlantısı: erişilebilen ilk hayvanın pasaportunu açar. */
    @GetMapping("/passport")
    public String passportShortcut(RedirectAttributes ra) {
        List<Pet> pets = petService.listFor(currentUserService.get());
        if (pets.isEmpty()) {
            Flash.info(ra, "Henüz kayıtlı evcil hayvan yok. Önce yeni bir hayvan ekleyin.");
            return "redirect:/pets/new";
        }
        return "redirect:/pets/" + pets.get(0).getId();
    }

    /* ── Yeni kayıt ───────────────────────────────────────── */

    @GetMapping("/pets/new")
    public String newForm(@RequestParam(required = false) Long created, Model model) {
        AppUser me = currentUserService.get();
        PetForm form = new PetForm();
        form.setMicrochipNo(randomChip());
        model.addAttribute("petForm", form);
        if (created != null) {
            Pet pet = petService.getAccessible(created, me);
            model.addAttribute("createdPet", pet);
        }
        return prepareForm(model, me);
    }

    @PostMapping("/pets")
    public String create(@Valid @ModelAttribute("petForm") PetForm form, BindingResult br,
                         Model model, RedirectAttributes ra) {
        AppUser me = currentUserService.get();
        form.setId(null);
        if (!br.hasErrors()) {
            try {
                Pet pet = petService.register(form, me);
                Flash.success(ra, "✅ " + pet.getName() + " pasaportu oluşturuldu! No: " + pet.getPassportNo());
                return "redirect:/pets/new?created=" + pet.getId();
            } catch (BusinessException e) {
                FormErrors.reject(br, e);
            }
        }
        return prepareForm(model, me);
    }

    /* ── Pasaport ─────────────────────────────────────────── */

    @GetMapping("/pets/{id}")
    public String passport(@PathVariable Long id, @RequestParam(defaultValue = "vaccines") String tab, Model model) {
        AppUser me = currentUserService.get();
        Pet pet = petService.getAccessible(id, me);
        model.addAttribute("pet", pet);
        model.addAttribute("pets", petService.listFor(me));
        model.addAttribute("canEdit", petService.canEdit(pet, me));
        model.addAttribute("canDelete", petService.canDelete(pet, me));
        model.addAttribute("weightLabels", pet.getWeights().stream().map(w -> w.getDate().format(TR_DATE)).toList());
        model.addAttribute("weightValues", pet.getWeights().stream().map(WeightRecord::getWeight).toList());
        model.addAttribute("tab", tab);
        return "pets/passport";
    }

    @PostMapping("/pets/{id}/weights")
    public String addWeight(@PathVariable Long id, @RequestParam(required = false) String weight, RedirectAttributes ra) {
        try {
            Double kg = parseWeight(weight);
            petService.addWeight(id, kg, currentUserService.get());
            Flash.success(ra, "✅ Güncel kilo (" + kg + " kg) kaydedildi.");
        } catch (BusinessException e) {
            Flash.error(ra, e.getMessage());
        }
        return "redirect:/pets/" + id + "?tab=weight";
    }

    /* ── Düzenleme ────────────────────────────────────────── */

    @GetMapping("/pets/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        AppUser me = currentUserService.get();
        Pet pet = petService.getAccessible(id, me);
        model.addAttribute("petForm", PetForm.from(pet));
        model.addAttribute("editedPet", pet);
        return prepareForm(model, me);
    }

    @PostMapping("/pets/{id}")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("petForm") PetForm form, BindingResult br,
                         Model model, RedirectAttributes ra) {
        AppUser me = currentUserService.get();
        form.setId(id);
        if (!br.hasErrors()) {
            try {
                Pet pet = petService.update(id, form, me);
                Flash.success(ra, "✅ " + pet.getName() + " bilgileri güncellendi.");
                return "redirect:/pets/" + id;
            } catch (BusinessException e) {
                FormErrors.reject(br, e);
            }
        }
        model.addAttribute("editedPet", petService.getAccessible(id, me));
        return prepareForm(model, me);
    }

    /* ── Silme (vefat kaydı) ──────────────────────────────── */

    @PostMapping("/pets/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes ra) {
        AppUser me = currentUserService.get();
        Pet pet = petService.delete(id, me);
        Flash.info(ra, "🕊️ " + pet.getName() + " için vefat kaydı oluşturuldu; pasaport ve takvim kaldırıldı. Başınız sağ olsun.");
        return me.isOwner() ? "redirect:/dashboard" : "redirect:/pets";
    }

    /* ── Yardımcılar ──────────────────────────────────────── */

    private String prepareForm(Model model, AppUser me) {
        model.addAttribute("speciesList", PetService.SPECIES);
        model.addAttribute("bloodTypes", PetService.BLOOD_TYPES);
        if (!me.isOwner()) {
            model.addAttribute("owners", userService.owners());
        }
        return "pets/form";
    }

    private static String randomChip() {
        return "MC" + (100_000_000 + RANDOM.nextInt(900_000_000));
    }

    private static Double parseWeight(String value) {
        try {
            return Double.valueOf(value.trim().replace(',', '.'));
        } catch (RuntimeException e) {
            throw new BusinessException("Lütfen geçerli bir kilo giriniz.");
        }
    }
}
