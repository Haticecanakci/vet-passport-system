package com.example.vetpassport.config;

import com.example.vetpassport.entity.*;
import com.example.vetpassport.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Uygulama ilk açıldığında (veritabanı boşsa) örnek verileri yükler.
 * Veriler app.js'teki başlangıç (seed) verilerinden taşınmıştır; tarihler yükleme gününe göre hesaplanır.
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final UserRepository userRepository;
    private final ClinicRepository clinicRepository;
    private final PetRepository petRepository;
    private final AppointmentRepository appointmentRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(UserRepository userRepository, ClinicRepository clinicRepository,
                           PetRepository petRepository, AppointmentRepository appointmentRepository,
                           PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.clinicRepository = clinicRepository;
        this.petRepository = petRepository;
        this.appointmentRepository = appointmentRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }
        LocalDate today = LocalDate.now();

        /* ── Klinikler ── */
        Clinic pati = clinicRepository.save(new Clinic("Pati Veteriner Kliniği",
                "Bağcılar Mah. Çiçek Sk. No:12, İstanbul", "İstanbul", "Bağcılar",
                "0212 555 1234", true, "08:00 – 22:00"));
        Clinic dost = clinicRepository.save(new Clinic("Dost Hayvan Hastanesi",
                "Kadıköy, Moda Cd. No:45, İstanbul", "İstanbul", "Kadıköy",
                "0216 444 9876", true, "00:00 – 24:00 (Nöbetçi)"));
        Clinic minik = clinicRepository.save(new Clinic("Minik Patiler Kliniği",
                "Üsküdar, Paşa Sk. No:8, İstanbul", "İstanbul", "Üsküdar",
                "0216 333 7788", false, "09:00 – 18:00"));

        /* ── Kullanıcılar ── */
        user("admin", "admin123", "Sistem Yöneticisi", "admin@vetpassport.com", "0212 000 0000", Role.ADMIN, null);
        AppUser ahmet = user("ahmet", "123456", "Ahmet Yılmaz", "ahmet@vetpassport.com", "0551 045 6810", Role.OWNER, null);
        AppUser selin = user("selin", "123456", "Dr. Selin Demir", "selin@vetpassport.com", "0532 111 2233", Role.VET, pati);
        user("ayse", "123456", "Dr. Ayşe Kaya", "ayse@vetpassport.com", "0532 222 3344", Role.VET, pati);
        AppUser murat = user("murat", "123456", "Dr. Murat Çelik", "murat@vetpassport.com", "0533 333 4455", Role.VET, dost);
        user("hasan", "123456", "Dr. Hasan Öz", "hasan@vetpassport.com", "0533 444 5566", Role.VET, dost);
        user("fatma", "123456", "Dr. Fatma Arslan", "fatma@vetpassport.com", "0534 555 6677", Role.VET, minik);

        /* ── Hayvanlar ── */
        Pet pamuq = pet("VPP-2024-PET001", "Pamuq", "Kedi", "Van Kedisi", "Dişi", LocalDate.of(2021, 3, 15),
                "Beyaz", "MC123456789", "🐱", ahmet, LocalDate.of(2024, 1, 10));
        Pet karabas = pet("VPP-2024-PET002", "Karabaş", "Köpek", "Labrador Retriever", "Erkek",
                LocalDate.of(2020, 7, 22), "Siyah", "MC987654321", "🐶", ahmet, LocalDate.of(2024, 2, 5));

        /* ── Aşılar ── */
        vaccine(pamuq, "Kuduz Aşısı", today.minusDays(14), null, null, null, "");
        vaccine(pamuq, "İç Parazit Tedavisi", today.plusDays(7), null, null, null, "");
        vaccine(pamuq, "FeLV (Kedi Lösemi)", today.minusDays(90), today.minusDays(90),
                "Dr. Selin Demir", "B2024-FLV", "Tolerans iyi.");
        vaccine(karabas, "Karma Aşı (DHPPi+L)", today.minusDays(5), null, null, null, "");
        vaccine(karabas, "Kuduz Aşısı (Yıllık)", today.plusDays(21), null, null, null, "");
        vaccine(karabas, "Bordetella (Kulüp Öksürüğü)", today.minusDays(180), today.minusDays(180),
                "Dr. Murat Çelik", "B2024-BRD", "Buster ile aynı gün.");

        /* ── Muayeneler ve reçeteler ── */
        Exam ex1 = exam(pamuq, selin, today.minusDays(90), "İştahsızlık, uyuşukluk",
                "Hafif anemi – demir takviyesi önerildi", "Ferrodex 0.5 ml IM x3 gün",
                "Kontrol randevusu 2 hafta sonra.", 4.2, "Yüksek proteinli mama önerildi.");
        ex1.addPrescriptionItem(new PrescriptionItem("Ferrodex", "0.5 ml", "IM", "Günde 1", "3 gün"));
        ex1.addPrescriptionItem(new PrescriptionItem("Vit B12 Tableti", "1 tablet", "PO", "Günde 1", "10 gün"));

        Exam ex2 = exam(pamuq, selin, today.minusDays(30), "Kulak kaşıma", "Otitis externa",
                "Surolan kulak damlası 7 gün", "Kulak temizliği yapıldı.", 4.4, "Kulak ıslatılmamalı.");
        ex2.addPrescriptionItem(new PrescriptionItem("Surolan Kulak Damlası", "5 damla", "Kulağa", "Günde 2", "7 gün"));

        exam(karabas, murat, today.minusDays(60), "Yıllık kontrol", "Genel durum iyi", "Dış parazit spreyi",
                "Diş taşı var – 6 ay içinde diş temizliği önerildi.", 28.5, null);

        /* ── Kilo kayıtları ── */
        weight(pamuq, today.minusDays(180), 3.8);
        weight(pamuq, today.minusDays(90), 4.2);
        weight(pamuq, today.minusDays(30), 4.4);
        weight(pamuq, today, 4.5);
        weight(karabas, today.minusDays(180), 25.1);
        weight(karabas, today.minusDays(90), 27.0);
        weight(karabas, today.minusDays(60), 28.5);
        weight(karabas, today, 29.2);

        petRepository.save(pamuq);
        petRepository.save(karabas);

        /* ── Randevular ── */
        appointment(pamuq, pati, selin, today.plusDays(7), LocalTime.of(10, 0), "İç Parazit Tedavisi",
                AppointmentStatus.CONFIRMED);
        appointment(karabas, dost, murat, today.plusDays(21), LocalTime.of(14, 30), "Yıllık Kuduz Aşısı",
                AppointmentStatus.CONFIRMED);
        appointment(pamuq, pati, selin, today.minusDays(30), LocalTime.of(11, 0), "Kulak Muayenesi",
                AppointmentStatus.COMPLETED);

        log.info("[VetPassport] Başlangıç verileri yüklendi. Hesaplar: admin/admin123, ahmet/123456, selin/123456");
    }

    private AppUser user(String username, String password, String fullName, String email, String phone,
                         Role role, Clinic clinic) {
        AppUser u = new AppUser(username, passwordEncoder.encode(password), fullName, email, phone, role);
        u.setClinic(clinic);
        return userRepository.save(u);
    }

    private Pet pet(String passportNo, String name, String species, String breed, String gender,
                    LocalDate birthDate, String color, String chip, String emoji, AppUser owner, LocalDate createdAt) {
        Pet p = new Pet();
        p.setPassportNo(passportNo);
        p.setName(name);
        p.setSpecies(species);
        p.setBreed(breed);
        p.setGender(gender);
        p.setBirthDate(birthDate);
        p.setColor(color);
        p.setMicrochipNo(chip);
        p.setPhotoEmoji(emoji);
        p.setBloodType("Bilinmiyor");
        p.setSterilized(true);
        p.setOwner(owner);
        p.setCreatedAt(createdAt);
        return petRepository.save(p);
    }

    private void vaccine(Pet pet, String name, LocalDate scheduled, LocalDate administered, String vetName,
                         String batchNo, String notes) {
        Vaccine v = new Vaccine(pet, name, scheduled, notes);
        v.setAdministeredDate(administered);
        v.setVetName(vetName);
        v.setBatchNo(batchNo);
        pet.getVaccines().add(v);
    }

    private Exam exam(Pet pet, AppUser vet, LocalDate date, String complaint, String diagnosis, String treatment,
                      String notes, Double weight, String prescriptionNotes) {
        Exam e = new Exam();
        e.setPet(pet);
        e.setVet(vet);
        e.setVetName(vet.getFullName());
        e.setDate(date);
        e.setComplaint(complaint);
        e.setDiagnosis(diagnosis);
        e.setTreatment(treatment);
        e.setNotes(notes);
        e.setWeight(weight);
        e.setPrescriptionNotes(prescriptionNotes);
        pet.getExams().add(e);
        return e;
    }

    private void weight(Pet pet, LocalDate date, double kg) {
        pet.getWeights().add(new WeightRecord(pet, date, kg));
    }

    private void appointment(Pet pet, Clinic clinic, AppUser vet, LocalDate date, LocalTime time, String reason,
                             AppointmentStatus status) {
        Appointment a = new Appointment();
        a.setPet(pet);
        a.setClinic(clinic);
        a.setVet(vet);
        a.setVetName(vet.getFullName());
        a.setDate(date);
        a.setTime(time);
        a.setReason(reason);
        a.setStatus(status);
        appointmentRepository.save(a);
    }
}
