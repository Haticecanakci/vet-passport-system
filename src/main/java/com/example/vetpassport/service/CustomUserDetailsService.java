package com.example.vetpassport.service;

import com.example.vetpassport.entity.AppUser;
import com.example.vetpassport.repository.UserRepository;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * Spring Security için kullanıcı yükleyici. Kullanıcı adı veya e-posta ile giriş yapılabilir.
 * Kilitli hesaplar accountLocked olarak işaretlenir → giriş LockedException ile reddedilir.
 * Onay bekleyen veteriner başvuruları disabled olarak işaretlenir → giriş DisabledException ile reddedilir.
 */
@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public CustomUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String login) throws UsernameNotFoundException {
        String value = login == null ? "" : login.trim();
        AppUser user = userRepository.findByUsername(value)
                .or(() -> userRepository.findByEmailIgnoreCase(value))
                .orElseThrow(() -> new UsernameNotFoundException("Kullanıcı bulunamadı: " + value));

        return User.withUsername(user.getUsername())
                .password(user.getPassword())
                .roles(user.getRole().name())
                .accountLocked(user.isLocked())
                .disabled(user.isPendingApproval())
                .build();
    }
}
