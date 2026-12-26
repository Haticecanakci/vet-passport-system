package com.example.vetpassport.entity;

import jakarta.persistence.*;

import java.util.ArrayList;
import java.util.List;

/** Veteriner kliniği. Hekim kadrosu, kliniğe bağlı VET kullanıcılarıdır. */
@Entity
@Table(name = "clinics")
public class Clinic {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false)
    private String address;

    @Column(length = 50)
    private String city;

    @Column(length = 50)
    private String district;

    @Column(length = 30)
    private String phone;

    @Column(nullable = false)
    private boolean onDuty;

    @Column(length = 60)
    private String workingHours;

    @OneToMany(mappedBy = "clinic")
    @OrderBy("fullName ASC")
    private List<AppUser> vets = new ArrayList<>();

    public Clinic() {
    }

    public Clinic(String name, String address, String city, String district, String phone,
                  boolean onDuty, String workingHours) {
        this.name = name;
        this.address = address;
        this.city = city;
        this.district = district;
        this.phone = phone;
        this.onDuty = onDuty;
        this.workingHours = workingHours;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public String getDistrict() { return district; }
    public void setDistrict(String district) { this.district = district; }
    public String getPhone() { return phone; }
    /** "Hemen Ara" linkleri için: tel:+90XXXXXXXXXX */
    public String getTelUri() { return PhoneNumbers.toTelUri(phone); }
    public void setPhone(String phone) { this.phone = phone; }
    public boolean isOnDuty() { return onDuty; }
    public void setOnDuty(boolean onDuty) { this.onDuty = onDuty; }
    public String getWorkingHours() { return workingHours; }
    public void setWorkingHours(String workingHours) { this.workingHours = workingHours; }
    public List<AppUser> getVets() { return vets; }
    public void setVets(List<AppUser> vets) { this.vets = vets; }
}
