package com.example.vetpassport.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.authentication.AccountStatusUserDetailsChecker;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;

import static org.springframework.security.web.util.matcher.AntPathRequestMatcher.antMatcher;

/**
 * Güvenlik yapılandırması:
 * - BCrypt ile şifrelenmiş parolalar, /login adresinde form ile giriş
 * - Rol bazlı erişim: /admin/** → ADMIN, /vet/** → VET, diğer uygulama sayfaları → giriş yapmış kullanıcı
 * - Ana sayfa ve acil durum kartı girişsiz erişilebilir
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * Hesap durumu (kilitli / onay bekliyor) ŞİFRE doğrulandıktan SONRA kontrol edilir:
     * yanlış şifre girene "hesap kilitli / onay bekliyor" bilgisi verilmez, yalnızca "hatalı" denir.
     */
    @Bean
    public DaoAuthenticationProvider authenticationProvider(UserDetailsService userDetailsService,
                                                            PasswordEncoder passwordEncoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        provider.setPreAuthenticationChecks(user -> { });
        provider.setPostAuthenticationChecks(new AccountStatusUserDetailsChecker());
        return provider;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, UserDetailsService userDetailsService)
            throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(antMatcher("/"), antMatcher("/login"), antMatcher("/register"),
                        antMatcher("/forgot-password"), antMatcher("/reset-password"),
                        antMatcher("/emergency"), antMatcher("/error"), antMatcher("/favicon.ico"),
                        antMatcher("/css/**"), antMatcher("/js/**"), antMatcher("/images/**")).permitAll()
                .requestMatchers(antMatcher("/h2-console/**")).permitAll()
                .requestMatchers(antMatcher("/admin/**")).hasRole("ADMIN")
                .requestMatchers(antMatcher("/vet/**")).hasRole("VET")
                .anyRequest().authenticated())
            .formLogin(form -> form
                .loginPage("/login")
                .loginProcessingUrl("/login")
                .usernameParameter("username")
                .passwordParameter("password")
                .defaultSuccessUrl("/dashboard", true)
                .failureHandler(loginFailureHandler())
                .permitAll())
            .rememberMe(remember -> remember
                .key("vetpassport-remember-me")
                .rememberMeParameter("remember-me")
                .tokenValiditySeconds(14 * 24 * 60 * 60)
                .userDetailsService(userDetailsService))
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login?logout")
                .deleteCookies("JSESSIONID", "remember-me")
                .permitAll())
            /* H2 konsolu kendi formlarını kullanır ve iframe içinde çalışır. */
            .csrf(csrf -> csrf.ignoringRequestMatchers(antMatcher("/h2-console/**")))
            .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()));

        return http.build();
    }

    /** Kilitli hesapta ?locked, onay bekleyen başvuruda ?pending, diğer hatalarda ?error ile döner. */
    private AuthenticationFailureHandler loginFailureHandler() {
        return (request, response, exception) -> {
            String target = exception instanceof LockedException ? "/login?locked"
                    : exception instanceof DisabledException ? "/login?pending"
                    : "/login?error";
            response.sendRedirect(request.getContextPath() + target);
        };
    }
}
