package com.example.vetpassport.controller;

import com.example.vetpassport.service.BusinessException;
import org.springframework.validation.BindingResult;

/** İş kuralı hatalarını form alanına (veya genel hata olarak forma) bağlar. */
final class FormErrors {

    private FormErrors() {
    }

    static void reject(BindingResult br, BusinessException e) {
        if (e.getField() != null) {
            br.rejectValue(e.getField(), "business", e.getMessage());
        } else {
            br.reject("business", e.getMessage());
        }
    }
}
