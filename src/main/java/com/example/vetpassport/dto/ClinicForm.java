package com.example.vetpassport.dto;

import com.example.vetpassport.entity.Clinic;
import jakarta.validation.constraints.*;

/** Yönetici panelindeki klinik ekleme / düzenleme formu. */
public class ClinicForm {

    private Long id;

    @NotBlank(message = "Klinik adı boş bırakılamaz.")
    @Size(max = 120, message = "Klinik adı en fazla 120 karakter olabilir.")
    private String name;

    @NotBlank(message = "Adres boş bırakılamaz.")
    @Size(max = 255, message = "Adres en fazla 255 karakter olabilir.")
    private String address;

    @NotBlank(message = "Şehir boş bırakılamaz.")
    private String city;

    @NotBlank(message = "İlçe boş bırakılamaz.")
    private String district;

    @NotBlank(message = "Telefon boş bırakılamaz.")
    @Pattern(regexp = "^[0-9 +()-]{10,20}$", message = "Geçerli bir telefon numarası giriniz (örn. 0212 555 1234).")
    private String phone;

    @NotBlank(message = "Çalışma saatleri boş bırakılamaz.")
    private String workingHours;

    private boolean onDuty;

    public static ClinicForm from(Clinic c) {
        ClinicForm f = new ClinicForm();
        f.id = c.getId();
        f.name = c.getName();
        f.address = c.getAddress();
        f.city = c.getCity();
        f.district = c.getDistrict();
        f.phone = c.getPhone();
        f.workingHours = c.getWorkingHours();
        f.onDuty = c.isOnDuty();
        return f;
    }

    public boolean isNew() { return id == null; }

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
    public void setPhone(String phone) { this.phone = phone; }
    public String getWorkingHours() { return workingHours; }
    public void setWorkingHours(String workingHours) { this.workingHours = workingHours; }
    public boolean isOnDuty() { return onDuty; }
    public void setOnDuty(boolean onDuty) { this.onDuty = onDuty; }
}
