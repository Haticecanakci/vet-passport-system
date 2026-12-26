package com.example.vetpassport.service;

import com.example.vetpassport.dto.PetForm;
import com.example.vetpassport.entity.*;
import com.example.vetpassport.repository.PetRepository;
import com.example.vetpassport.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.util.*;

@Service
@Transactional(readOnly = true)
public class PetService {

    /** Kayıt formundaki tür seçenekleri. */
    public static final List<String> SPECIES = List.of("Kedi", "Köpek", "Tavşan", "Kuş", "Hamster / Kemirgen", "Diğer");

    /** Türe göre standart aşı takvimi (app.js VACCINE_SCHEDULES): aşı adı → kayıt tarihinden gün farkı. */
    private static final Map<String, List<Map.Entry<String, Integer>>> VACCINE_SCHEDULES = Map.of(
            "Kedi", List.of(
                    Map.entry("Tricat (İlk Doz)", 7),
                    Map.entry("Tricat (Rapel)", 28),
                    Map.entry("FeLV (Kedi Lösemi)", 56),
                    Map.entry("Kuduz Aşısı", 84),
                    Map.entry("Yıllık Rapel", 365)),
            "Köpek", List.of(
                    Map.entry("Karma Aşı DHPPi (İlk Doz)", 7),
                    Map.entry("Karma Aşı DHPPi (Rapel)", 28),
                    Map.entry("Bordetella", 42),
                    Map.entry("Kuduz Aşısı", 84),
                    Map.entry("Yıllık Rapel", 365)),
            "Kuş", List.of(
                    Map.entry("Newcastle Hastalığı Aşısı", 14),
                    Map.entry("Poliomyelit Aşısı", 42)),
            "Tavşan", List.of(
                    Map.entry("VHD Aşısı", 30),
                    Map.entry("Miyomatozis Aşısı", 60)),
            "Hamster / Kemirgen", List.of(
                    Map.entry("Genel Sağlık Kontrolü", 14)),
            "Diğer", List.of(
                    Map.entry("Genel Sağlık Kontrolü", 14))
    );

    private static final String ID_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final PetRepository petRepository;
    private final UserRepository userRepository;

    public PetService(PetRepository petRepository, UserRepository userRepository) {
        this.petRepository = petRepository;
        this.userRepository = userRepository;
    }

    /* ── Erişim kuralları ─────────────────────────────────── */

    /** Hayvan sahibi yalnızca kendi hayvanlarını görebilir; veteriner ve yönetici tümünü görür. */
    public boolean canView(Pet pet, AppUser user) {
        return !user.isOwner() || pet.getOwner().getId().equals(user.getId());
    }

    public boolean canEdit(Pet pet, AppUser user) {
        return canView(pet, user);
    }

    /** Silme (vefat kaydı): hayvanın sahibi veya yönetici. */
    public boolean canDelete(Pet pet, AppUser user) {
        return user.isAdmin() || (user.isOwner() && pet.getOwner().getId().equals(user.getId()));
    }

    /** Erişim kontrolüyle hayvanı getirir; başkasının hayvanına erişim 403 verir. */
    public Pet getAccessible(Long id, AppUser user) {
        Pet pet = petRepository.findById(id).orElseThrow(() -> new NotFoundException("Hayvan kaydı bulunamadı."));
        if (!canView(pet, user)) {
            throw new AccessDeniedException("Bu hayvanın kayıtlarını görüntüleme yetkiniz yok.");
        }
        return pet;
    }

    /* ── Listeleme ────────────────────────────────────────── */

    public List<Pet> listFor(AppUser user) {
        return user.isOwner() ? petRepository.findByOwnerOrderByNameAsc(user) : petRepository.findAllByOrderByNameAsc();
    }

    /** Filtreli liste: ad, çip/pasaport no, tür. */
    public List<Pet> search(AppUser user, String name, String chip, String species) {
        Long ownerId = user.isOwner() ? user.getId() : null;
        return petRepository.search(ownerId, UserService.blankToNull(name),
                UserService.blankToNull(chip), UserService.blankToNull(species));
    }

    public List<Pet> quickSearch(String q) {
        return UserService.isBlank(q) ? List.of() : petRepository.quickSearch(q.trim());
    }

    /** Acil durum kartı: mikroçip veya pasaport numarasıyla tam eşleşme (girişsiz erişim). */
    public Optional<Pet> findForEmergency(String q) {
        if (UserService.isBlank(q)) return Optional.empty();
        String v = q.trim();
        return petRepository.findFirstByMicrochipNoIgnoreCaseOrPassportNoIgnoreCase(v, v);
    }

    public long count() { return petRepository.count(); }

    /* ── Kayıt / güncelleme / silme ───────────────────────── */

    /**
     * Yeni hayvan kaydı (app.js registerPet):
     * 1. Benzersiz pasaport numarası üretilir (VPP-YIL-XXXXXX)
     * 2. Türe özel başlangıç aşı takvimi oluşturulur
     * 3. Girilen kilo ilk kilo kaydı olarak eklenir
     */
    @Transactional
    public Pet register(PetForm form, AppUser currentUser) {
        if (form.getWeight() == null) {
            throw new BusinessException("weight", "Mevcut kilo boş bırakılamaz.");
        }
        checkMicrochip(form.getMicrochipNo(), null);

        Pet pet = new Pet();
        pet.setPassportNo(generatePassportNo());
        pet.setCreatedAt(LocalDate.now());
        applyForm(pet, form, currentUser);

        LocalDate today = LocalDate.now();
        for (Map.Entry<String, Integer> item : VACCINE_SCHEDULES.getOrDefault(pet.getSpecies(), List.of())) {
            pet.getVaccines().add(new Vaccine(pet, item.getKey(), today.plusDays(item.getValue()),
                    "Otomatik oluşturuldu – " + pet.getSpecies() + " standart takvimi"));
        }
        pet.getWeights().add(new WeightRecord(pet, today, form.getWeight()));

        return petRepository.save(pet);
    }

    @Transactional
    public Pet update(Long id, PetForm form, AppUser currentUser) {
        Pet pet = getAccessible(id, currentUser);
        if (!canEdit(pet, currentUser)) {
            throw new AccessDeniedException("Bu kaydı düzenleme yetkiniz yok.");
        }
        checkMicrochip(form.getMicrochipNo(), id);
        applyForm(pet, form, currentUser);
        return pet;
    }

    /** Vefat kaydı: hayvan ve bağlı aşı, muayene, kilo ve randevu kayıtları silinir. */
    @Transactional
    public Pet delete(Long id, AppUser currentUser) {
        Pet pet = getAccessible(id, currentUser);
        if (!canDelete(pet, currentUser)) {
            throw new AccessDeniedException("Bu kaydı silme yetkiniz yok.");
        }
        petRepository.delete(pet);
        return pet;
    }

    @Transactional
    public void addWeight(Long petId, Double weight, AppUser currentUser) {
        if (weight == null || weight <= 0 || weight > 200) {
            throw new BusinessException("Lütfen 0 ile 200 kg arasında geçerli bir kilo giriniz.");
        }
        Pet pet = getAccessible(petId, currentUser);
        pet.getWeights().add(new WeightRecord(pet, LocalDate.now(), weight));
    }

    /* ── Yardımcılar ──────────────────────────────────────── */

    private void applyForm(Pet pet, PetForm form, AppUser currentUser) {
        pet.setName(form.getName().trim());
        pet.setSpecies(form.getSpecies());
        pet.setBreed(form.getBreed().trim());
        pet.setGender(form.getGender());
        pet.setBirthDate(form.getBirthDate());
        pet.setColor(UserService.blankToNull(form.getColor()));
        pet.setPhotoEmoji(UserService.isBlank(form.getPhotoEmoji()) ? "🐾" : form.getPhotoEmoji());
        pet.setBloodType(form.getBloodType());
        pet.setMicrochipNo(form.getMicrochipNo().trim().toUpperCase(Locale.ROOT));
        pet.setSterilized(!"Hayır".equals(form.getSterilized()));
        pet.setAllergies(UserService.blankToNull(form.getAllergies()));

        if (currentUser.isOwner()) {
            /* Hayvan sahibi için sahip her zaman oturumdaki kullanıcıdır. */
            pet.setOwner(currentUser);
        } else {
            if (form.getOwnerId() == null) {
                throw new BusinessException("ownerId", "Lütfen hayvanın sahibini seçiniz.");
            }
            AppUser owner = userRepository.findById(form.getOwnerId())
                    .filter(AppUser::isOwner)
                    .orElseThrow(() -> new BusinessException("ownerId", "Seçilen hayvan sahibi bulunamadı."));
            pet.setOwner(owner);
        }
    }

    private void checkMicrochip(String microchipNo, Long id) {
        String chip = microchipNo.trim();
        boolean taken = id == null
                ? petRepository.existsByMicrochipNoIgnoreCase(chip)
                : petRepository.existsByMicrochipNoIgnoreCaseAndIdNot(chip, id);
        if (taken) {
            throw new BusinessException("microchipNo", "Bu mikroçip numarası başka bir hayvana kayıtlı.");
        }
    }

    private String generatePassportNo() {
        String no;
        do {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 6; i++) {
                sb.append(ID_CHARS.charAt(RANDOM.nextInt(ID_CHARS.length())));
            }
            no = "VPP-" + LocalDate.now().getYear() + "-" + sb;
        } while (petRepository.existsByPassportNo(no));
        return no;
    }
}
