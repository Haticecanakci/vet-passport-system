package com.example.vetpassport.entity;

import jakarta.persistence.*;

/** Reçetedeki tek bir ilaç satırı. */
@Entity
@Table(name = "prescription_items")
public class PrescriptionItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "exam_id", nullable = false)
    private Exam exam;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(length = 60)
    private String dose;

    @Column(length = 60)
    private String route;

    @Column(length = 60)
    private String frequency;

    @Column(length = 60)
    private String duration;

    public PrescriptionItem() {
    }

    public PrescriptionItem(String name, String dose, String route, String frequency, String duration) {
        this.name = name;
        this.dose = dose;
        this.route = route;
        this.frequency = frequency;
        this.duration = duration;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Exam getExam() { return exam; }
    public void setExam(Exam exam) { this.exam = exam; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDose() { return dose; }
    public void setDose(String dose) { this.dose = dose; }
    public String getRoute() { return route; }
    public void setRoute(String route) { this.route = route; }
    public String getFrequency() { return frequency; }
    public void setFrequency(String frequency) { this.frequency = frequency; }
    public String getDuration() { return duration; }
    public void setDuration(String duration) { this.duration = duration; }
}
