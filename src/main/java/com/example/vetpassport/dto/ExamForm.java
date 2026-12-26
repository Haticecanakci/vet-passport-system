package com.example.vetpassport.dto;

import jakarta.validation.constraints.*;

import java.util.ArrayList;
import java.util.List;

/** Veteriner muayene + reçete formu. */
public class ExamForm {

    @NotNull(message = "Lütfen muayene edilecek hastayı seçiniz.")
    private Long petId;

    private Long appointmentId;

    @NotNull(message = "Tartılan kilo boş bırakılamaz.")
    @Positive(message = "Kilo sıfırdan büyük olmalıdır.")
    @Max(value = 200, message = "Kilo 200 kg'dan büyük olamaz.")
    private Double weight;

    @NotBlank(message = "Geliş şikayeti ve klinik bulgular boş bırakılamaz.")
    @Size(max = 1000, message = "Şikayet en fazla 1000 karakter olabilir.")
    private String complaint;

    @NotBlank(message = "Klinik teşhis boş bırakılamaz.")
    @Size(max = 500, message = "Teşhis en fazla 500 karakter olabilir.")
    private String diagnosis;

    @Size(max = 1000, message = "Tedavi en fazla 1000 karakter olabilir.")
    private String treatment;

    @Size(max = 500, message = "Reçete notu en fazla 500 karakter olabilir.")
    private String prescriptionNotes;

    private List<MedicineForm> medicines = new ArrayList<>();

    public Long getPetId() { return petId; }
    public void setPetId(Long petId) { this.petId = petId; }
    public Long getAppointmentId() { return appointmentId; }
    public void setAppointmentId(Long appointmentId) { this.appointmentId = appointmentId; }
    public Double getWeight() { return weight; }
    public void setWeight(Double weight) { this.weight = weight; }
    public String getComplaint() { return complaint; }
    public void setComplaint(String complaint) { this.complaint = complaint; }
    public String getDiagnosis() { return diagnosis; }
    public void setDiagnosis(String diagnosis) { this.diagnosis = diagnosis; }
    public String getTreatment() { return treatment; }
    public void setTreatment(String treatment) { this.treatment = treatment; }
    public String getPrescriptionNotes() { return prescriptionNotes; }
    public void setPrescriptionNotes(String prescriptionNotes) { this.prescriptionNotes = prescriptionNotes; }
    public List<MedicineForm> getMedicines() { return medicines; }
    public void setMedicines(List<MedicineForm> medicines) { this.medicines = medicines; }
}
