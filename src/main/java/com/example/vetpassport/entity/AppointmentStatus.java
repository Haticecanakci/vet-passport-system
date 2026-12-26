package com.example.vetpassport.entity;

/** Randevu durumları. */
public enum AppointmentStatus {
    CONFIRMED("Onaylandı"),
    COMPLETED("Tamamlandı"),
    CANCELLED("İptal Edildi");

    private final String label;

    AppointmentStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
