package com.example.vetpassport.dto;

/** Muayene formundaki tek reçete satırı. Adı boş satırlar kaydedilmez. */
public class MedicineForm {

    private String name;
    private String dose;
    private String route = "Ağızdan (Oral)";
    private String frequency;
    private String duration;

    public MedicineForm() {
    }

    public MedicineForm(String name, String dose, String route, String frequency, String duration) {
        this.name = name;
        this.dose = dose;
        this.route = route;
        this.frequency = frequency;
        this.duration = duration;
    }

    public boolean isFilled() {
        return name != null && !name.isBlank();
    }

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
