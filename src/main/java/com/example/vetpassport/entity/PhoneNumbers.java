package com.example.vetpassport.entity;

/** Telefon numarasını "tel:" linkine uygun uluslararası biçime çevirir (0212 555 1234 → +902125551234). */
public final class PhoneNumbers {

    private PhoneNumbers() {
    }

    public static String toTelUri(String phone) {
        if (phone == null) {
            return null;
        }
        String digits = phone.replaceAll("\\D", "");
        if (digits.isEmpty()) {
            return null;
        }
        if (digits.startsWith("90") && digits.length() == 12) {
            return "tel:+" + digits;
        }
        if (digits.startsWith("0")) {
            digits = digits.substring(1);
        }
        return digits.length() == 10 ? "tel:+90" + digits : "tel:" + digits;
    }
}
