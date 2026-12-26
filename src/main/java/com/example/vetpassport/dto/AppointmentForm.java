package com.example.vetpassport.dto;

import jakarta.validation.constraints.*;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/** Yeni randevu formu. */
public class AppointmentForm {

    @NotNull(message = "Lütfen bir evcil hayvan seçiniz.")
    private Long petId;

    @NotNull(message = "Lütfen bir klinik seçiniz.")
    private Long clinicId;

    @NotNull(message = "Lütfen bir veteriner hekim seçiniz.")
    private Long vetId;

    @NotNull(message = "Randevu tarihi boş bırakılamaz.")
    @FutureOrPresent(message = "Geçmiş bir tarihe randevu alınamaz.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate date;

    @NotBlank(message = "Lütfen müsait saatlerden birini seçiniz.")
    @Pattern(regexp = "^([01]\\d|2[0-3]):[0-5]\\d$", message = "Geçersiz saat seçimi.")
    private String time;

    @NotBlank(message = "Lütfen işlem türünü seçiniz.")
    private String reason = "Genel Muayene & Check-up";

    public Long getPetId() { return petId; }
    public void setPetId(Long petId) { this.petId = petId; }
    public Long getClinicId() { return clinicId; }
    public void setClinicId(Long clinicId) { this.clinicId = clinicId; }
    public Long getVetId() { return vetId; }
    public void setVetId(Long vetId) { this.vetId = vetId; }
    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }
    public String getTime() { return time; }
    public void setTime(String time) { this.time = time; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
}
