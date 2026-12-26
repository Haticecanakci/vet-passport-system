package com.example.vetpassport.controller;

import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Yönlendirme sonrası gösterilecek bildirim (toast) mesajları. */
final class Flash {

    private Flash() {
    }

    static void success(RedirectAttributes ra, String message) {
        ra.addFlashAttribute("toast", message);
        ra.addFlashAttribute("toastType", "success");
    }

    static void info(RedirectAttributes ra, String message) {
        ra.addFlashAttribute("toast", message);
        ra.addFlashAttribute("toastType", "info");
    }

    static void error(RedirectAttributes ra, String message) {
        ra.addFlashAttribute("toast", message);
        ra.addFlashAttribute("toastType", "error");
    }
}
