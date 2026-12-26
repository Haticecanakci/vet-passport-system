package com.example.vetpassport.entity;

/** Sistemdeki kullanıcı rolleri. */
public enum Role {
    ADMIN("Yönetici"),
    OWNER("Hayvan Sahibi"),
    VET("Veteriner Hekim");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
