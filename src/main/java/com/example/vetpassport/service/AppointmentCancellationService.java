package com.example.vetpassport.service;

import com.example.vetpassport.entity.AppUser;
import com.example.vetpassport.entity.Appointment;
import com.example.vetpassport.entity.AppointmentStatus;
import com.example.vetpassport.repository.AppointmentRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Bir veteriner hekim kilitlendiğinde veya hesabı silindiğinde, bekleyen (onaylı) randevuları
 * iptal edilir ve ileri tarihli randevuların sahiplerine e-posta ile bilgi verilir.
 */
@Service
@Transactional(readOnly = true)
public class AppointmentCancellationService {

    private static final DateTimeFormatter TR_DATE = DateTimeFormatter.ofPattern("dd MMMM yyyy", Locale.of("tr", "TR"));
    private static final DateTimeFormatter TR_TIME = DateTimeFormatter.ofPattern("HH:mm");

    private final AppointmentRepository appointmentRepository;
    private final MailService mailService;
    private final String baseUrl;

    public AppointmentCancellationService(AppointmentRepository appointmentRepository, MailService mailService,
                                          @Value("${app.base-url:http://localhost:8080}") String baseUrl) {
        this.appointmentRepository = appointmentRepository;
        this.mailService = mailService;
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    }

    /** Hekimin iptal edilecek (onaylı) randevu sayısı: kilitleme/silme onay penceresi için. */
    public long countPendingForVet(AppUser vet) {
        return appointmentRepository.countByVetAndStatus(vet, AppointmentStatus.CONFIRMED);
    }

    /**
     * Hekimin onaylı randevularını iptal eder; bugün ve sonrasına ait olanların sahiplerine e-posta gönderir.
     *
     * @param reason e-postada gösterilecek sebep (ör. "hekim şu anda randevu kabul etmemektedir")
     * @return iptal edilen randevu sayısı
     */
    @Transactional
    public int cancelPendingForVet(AppUser vet, String reason) {
        List<Appointment> pending = appointmentRepository.findByVetAndStatus(vet, AppointmentStatus.CONFIRMED);
        LocalDate today = LocalDate.now();
        for (Appointment a : pending) {
            a.setStatus(AppointmentStatus.CANCELLED);
            if (!a.getDate().isBefore(today)) {
                notifyOwner(a, reason);
            }
        }
        return pending.size();
    }

    private void notifyOwner(Appointment a, String reason) {
        AppUser owner = a.getPet().getOwner();
        if (owner.getEmail() == null || owner.getEmail().isBlank()) {
            return;
        }
        String body = """
                Merhaba %s,

                %s için %s %s tarihinde %s kliniğinde %s ile olan randevunuz iptal edilmiştir.
                Sebep: %s.

                Aynı klinikteki başka bir hekimden veya farklı bir klinikten yeni randevu alabilirsiniz:
                %s/appointments

                Anlayışınız için teşekkür ederiz.
                VetPassport
                """.formatted(owner.getFullName(), a.getPet().getName(), a.getDate().format(TR_DATE),
                a.getTime().format(TR_TIME), a.getClinic().getName(), a.getVetName(), reason, baseUrl);
        mailService.send(owner.getEmail(), "VetPassport – Randevunuz İptal Edildi", body);
    }
}
