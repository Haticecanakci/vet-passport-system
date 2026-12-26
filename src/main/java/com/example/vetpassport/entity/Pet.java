package com.example.vetpassport.entity;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Evcil hayvan ve dijital sağlık pasaportu bilgileri. */
@Entity
@Table(name = "pets")
public class Pet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String passportNo;

    @Column(nullable = false, length = 60)
    private String name;

    @Column(nullable = false, length = 40)
    private String species;

    @Column(length = 80)
    private String breed;

    @Column(length = 10)
    private String gender;

    private LocalDate birthDate;

    @Column(length = 120)
    private String color;

    @Column(unique = true, length = 30)
    private String microchipNo;

    @Column(length = 10)
    private String photoEmoji;

    @Column(length = 40)
    private String bloodType;

    private Boolean sterilized;

    @Column(length = 500)
    private String allergies;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private AppUser owner;

    private LocalDate createdAt = LocalDate.now();

    /* Hayvan silindiğinde (vefat kaydı) bağlı tüm kayıtlar da silinir. */
    @OneToMany(mappedBy = "pet", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("scheduledDate ASC")
    private List<Vaccine> vaccines = new ArrayList<>();

    @OneToMany(mappedBy = "pet", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("date DESC, id DESC")
    private List<Exam> exams = new ArrayList<>();

    @OneToMany(mappedBy = "pet", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("date ASC, id ASC")
    private List<WeightRecord> weights = new ArrayList<>();

    @OneToMany(mappedBy = "pet", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("date ASC, time ASC")
    private List<Appointment> appointments = new ArrayList<>();

    /** Gecikmiş aşısı var mı? */
    public boolean hasOverdueVaccine() {
        return vaccines.stream().anyMatch(Vaccine::isOverdue);
    }

    /** En son tartılan kilo (kayıt yoksa null). */
    public Double getLatestWeight() {
        return weights.isEmpty() ? null : weights.get(weights.size() - 1).getWeight();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getPassportNo() { return passportNo; }
    public void setPassportNo(String passportNo) { this.passportNo = passportNo; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getSpecies() { return species; }
    public void setSpecies(String species) { this.species = species; }
    public String getBreed() { return breed; }
    public void setBreed(String breed) { this.breed = breed; }
    public String getGender() { return gender; }
    public void setGender(String gender) { this.gender = gender; }
    public LocalDate getBirthDate() { return birthDate; }
    public void setBirthDate(LocalDate birthDate) { this.birthDate = birthDate; }
    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }
    public String getMicrochipNo() { return microchipNo; }
    public void setMicrochipNo(String microchipNo) { this.microchipNo = microchipNo; }
    public String getPhotoEmoji() { return photoEmoji; }
    public void setPhotoEmoji(String photoEmoji) { this.photoEmoji = photoEmoji; }
    public String getBloodType() { return bloodType; }
    public void setBloodType(String bloodType) { this.bloodType = bloodType; }
    public Boolean getSterilized() { return sterilized; }
    public void setSterilized(Boolean sterilized) { this.sterilized = sterilized; }
    public String getAllergies() { return allergies; }
    public void setAllergies(String allergies) { this.allergies = allergies; }
    public AppUser getOwner() { return owner; }
    public void setOwner(AppUser owner) { this.owner = owner; }
    public LocalDate getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDate createdAt) { this.createdAt = createdAt; }
    public List<Vaccine> getVaccines() { return vaccines; }
    public void setVaccines(List<Vaccine> vaccines) { this.vaccines = vaccines; }
    public List<Exam> getExams() { return exams; }
    public void setExams(List<Exam> exams) { this.exams = exams; }
    public List<WeightRecord> getWeights() { return weights; }
    public void setWeights(List<WeightRecord> weights) { this.weights = weights; }
    public List<Appointment> getAppointments() { return appointments; }
    public void setAppointments(List<Appointment> appointments) { this.appointments = appointments; }
}
