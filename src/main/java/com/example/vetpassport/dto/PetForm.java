package com.example.vetpassport.dto;

import com.example.vetpassport.entity.Pet;
import jakarta.validation.constraints.*;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/** Yeni evcil hayvan kaydı / düzenleme formu. */
public class PetForm {

    private Long id;

    @NotBlank(message = "Hayvanın adı boş bırakılamaz.")
    @Size(max = 60, message = "Ad en fazla 60 karakter olabilir.")
    private String name;

    @NotBlank(message = "Lütfen türü seçiniz.")
    private String species = "Kedi";

    @NotBlank(message = "Irk / cins boş bırakılamaz.")
    @Size(max = 80, message = "Irk en fazla 80 karakter olabilir.")
    private String breed;

    @NotBlank(message = "Lütfen cinsiyet seçiniz.")
    private String gender = "Dişi";

    @NotNull(message = "Doğum tarihi boş bırakılamaz.")
    @PastOrPresent(message = "Doğum tarihi gelecekte olamaz.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate birthDate;

    @Size(max = 120, message = "Renk / özellik en fazla 120 karakter olabilir.")
    private String color;

    private String photoEmoji = "🐱";

    /** Yalnızca yeni kayıtta istenir (ilk kilo kaydı olarak saklanır). */
    @Positive(message = "Kilo sıfırdan büyük olmalıdır.")
    @Max(value = 200, message = "Kilo 200 kg'dan büyük olamaz.")
    private Double weight;

    private String bloodType = "Bilinmiyor";

    @NotBlank(message = "Mikroçip numarası boş bırakılamaz.")
    @Pattern(regexp = "^[A-Za-z0-9-]{6,30}$", message = "Mikroçip numarası 6-30 karakter, harf ve rakamlardan oluşmalıdır.")
    private String microchipNo;

    private String sterilized = "Evet";

    @Size(max = 500, message = "Alerji notu en fazla 500 karakter olabilir.")
    private String allergies;

    /** Veteriner / yönetici kayıtta sahibi seçer; hayvan sahibi için oturumdaki kullanıcı kullanılır. */
    private Long ownerId;

    public static PetForm from(Pet p) {
        PetForm f = new PetForm();
        f.id = p.getId();
        f.name = p.getName();
        f.species = p.getSpecies();
        f.breed = p.getBreed();
        f.gender = p.getGender();
        f.birthDate = p.getBirthDate();
        f.color = p.getColor();
        f.photoEmoji = p.getPhotoEmoji();
        f.bloodType = p.getBloodType();
        f.microchipNo = p.getMicrochipNo();
        f.sterilized = Boolean.FALSE.equals(p.getSterilized()) ? "Hayır" : "Evet";
        f.allergies = p.getAllergies();
        f.ownerId = p.getOwner().getId();
        return f;
    }

    public boolean isNew() { return id == null; }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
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
    public String getPhotoEmoji() { return photoEmoji; }
    public void setPhotoEmoji(String photoEmoji) { this.photoEmoji = photoEmoji; }
    public Double getWeight() { return weight; }
    public void setWeight(Double weight) { this.weight = weight; }
    public String getBloodType() { return bloodType; }
    public void setBloodType(String bloodType) { this.bloodType = bloodType; }
    public String getMicrochipNo() { return microchipNo; }
    public void setMicrochipNo(String microchipNo) { this.microchipNo = microchipNo; }
    public String getSterilized() { return sterilized; }
    public void setSterilized(String sterilized) { this.sterilized = sterilized; }
    public String getAllergies() { return allergies; }
    public void setAllergies(String allergies) { this.allergies = allergies; }
    public Long getOwnerId() { return ownerId; }
    public void setOwnerId(Long ownerId) { this.ownerId = ownerId; }
}
