package com.example.vetpassport.entity;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalTime;

/** Veteriner randevusu. Aynı hekime aynı gün ve saatte ikinci (iptal edilmemiş) randevu verilmez. */
@Entity
@Table(name = "appointments")
public class Appointment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pet_id", nullable = false)
    private Pet pet;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "clinic_id", nullable = false)
    private Clinic clinic;

    /** Randevu verilen hekim (hekim hesabı silinirse tamamlanmış kayıtlarda boş kalır, ad korunur). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "vet_id")
    private AppUser vet;

    @Column(length = 100)
    private String vetName;

    @Column(nullable = false)
    private LocalDate date;

    @Column(nullable = false)
    private LocalTime time;

    @Column(length = 120)
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private AppointmentStatus status = AppointmentStatus.CONFIRMED;

    private LocalDate createdAt = LocalDate.now();

    public boolean isConfirmed() { return status == AppointmentStatus.CONFIRMED; }
    public boolean isCompleted() { return status == AppointmentStatus.COMPLETED; }
    public boolean isCancelled() { return status == AppointmentStatus.CANCELLED; }
    /** Randevu bugüne mi ait? (Muayeneye yalnızca bugünkü randevular alınır.) */
    public boolean isToday() { return date != null && date.equals(java.time.LocalDate.now()); }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Pet getPet() { return pet; }
    public void setPet(Pet pet) { this.pet = pet; }
    public Clinic getClinic() { return clinic; }
    public void setClinic(Clinic clinic) { this.clinic = clinic; }
    public AppUser getVet() { return vet; }
    public void setVet(AppUser vet) { this.vet = vet; }
    public String getVetName() { return vetName; }
    public void setVetName(String vetName) { this.vetName = vetName; }
    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }
    public LocalTime getTime() { return time; }
    public void setTime(LocalTime time) { this.time = time; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public AppointmentStatus getStatus() { return status; }
    public void setStatus(AppointmentStatus status) { this.status = status; }
    public LocalDate getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDate createdAt) { this.createdAt = createdAt; }
}
