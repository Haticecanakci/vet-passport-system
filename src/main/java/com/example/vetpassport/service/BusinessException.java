package com.example.vetpassport.service;

/** İş kuralı ihlallerinde fırlatılır; mesajı kullanıcıya olduğu gibi (Türkçe) gösterilir. */
public class BusinessException extends RuntimeException {

    /** Hatanın bağlı olduğu form alanı (yoksa null → genel hata). */
    private final String field;

    public BusinessException(String message) {
        this(null, message);
    }

    public BusinessException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
