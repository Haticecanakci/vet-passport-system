package com.example.vetpassport.config;

import com.example.vetpassport.entity.AppUser;
import com.example.vetpassport.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Optional;

/**
 * Oturumu açıkken yönetici tarafından kilitlenen veya silinen kullanıcıyı
 * bir sonraki istekte oturumdan çıkarır ve giriş sayfasına yönlendirir.
 */
@Component
public class ActiveUserInterceptor implements HandlerInterceptor {

    private final UserRepository userRepository;

    public ActiveUserInterceptor(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            return true;
        }
        Optional<AppUser> user = userRepository.findByUsername(auth.getName());
        if (user.isPresent() && !user.get().isLocked()) {
            return true;
        }
        new SecurityContextLogoutHandler().logout(request, response, auth);
        response.sendRedirect(request.getContextPath() + (user.isPresent() ? "/login?locked" : "/login?deleted"));
        return false;
    }
}
