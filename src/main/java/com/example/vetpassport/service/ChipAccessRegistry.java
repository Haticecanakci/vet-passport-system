package com.example.vetpassport.service;

import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.SessionScope;

import java.io.Serializable;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Veterinerin bu oturumda çip / pasaport numarasıyla açtığı hayvanlar.
 * Acil durumda (ör. sokakta bulunan hayvan) kendi kliniğinin hastası olmayan bir hayvanı
 * tam numarayla bulan hekim, oturum boyunca o hayvanı görüntüleyip muayene kaydedebilir.
 * Muayene kaydedildiğinde hayvan zaten hekimin hasta listesine girer.
 */
@Component
@SessionScope
public class ChipAccessRegistry implements Serializable {

    private final Set<Long> petIds = ConcurrentHashMap.newKeySet();

    public void grant(Long petId) {
        if (petId != null) petIds.add(petId);
    }

    public boolean has(Long petId) {
        return petIds.contains(petId);
    }

    public Set<Long> petIds() {
        return Set.copyOf(petIds);
    }
}
