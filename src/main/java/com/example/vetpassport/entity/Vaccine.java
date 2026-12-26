package com.example.vetpassport.entity;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** Aşı / koruyucu tedavi kaydı. Durum (yapıldı/gecikmiş/yaklaşan) tarihlerden hesaplanır. */
@Entity
@Table(name = "vaccines")
public class Vaccine {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pet_id", nullable = false)
    private Pet pet;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false)
    private LocalDate scheduledDate;

    private LocalDate administeredDate;

    /** Aşıyı uygulayan hekimin adı (geçmiş kaydı olarak saklanır). */
    @Column(length = 100)
    private String vetName;

    @Column(length = 50)
    private String batchNo;

    @Column(length = 255)
    private String notes;

    public Vaccine() {
    }

    public Vaccine(Pet pet, String name, LocalDate scheduledDate, String notes) {
        this.pet = pet;
        this.name = name;
        this.scheduledDate = scheduledDate;
        this.notes = notes;
    }

    public boolean isDone() {
        return administeredDate != null;
    }

    public boolean isOverdue() {
        return !isDone() && scheduledDate.isBefore(LocalDate.now());
    }

    public boolean isUpcoming() {
        return !isDone() && !isOverdue();
    }

    /** "done" | "overdue" | "upcoming" */
    public String getStatus() {
        if (isDone()) return "done";
        return isOverdue() ? "overdue" : "upcoming";
    }

    /** Planlanan tarihe kalan gün (geçmişse negatif). */
    public long getDaysUntil() {
        return ChronoUnit.DAYS.between(LocalDate.now(), scheduledDate);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Pet getPet() { return pet; }
    public void setPet(Pet pet) { this.pet = pet; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public LocalDate getScheduledDate() { return scheduledDate; }
    public void setScheduledDate(LocalDate scheduledDate) { this.scheduledDate = scheduledDate; }
    public LocalDate getAdministeredDate() { return administeredDate; }
    public void setAdministeredDate(LocalDate administeredDate) { this.administeredDate = administeredDate; }
    public String getVetName() { return vetName; }
    public void setVetName(String vetName) { this.vetName = vetName; }
    public String getBatchNo() { return batchNo; }
    public void setBatchNo(String batchNo) { this.batchNo = batchNo; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
