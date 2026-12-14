package com.ykskocluk.security;

import com.ykskocluk.user.repository.KullaniciRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class WebSecurity {
    @Bean
    BCryptPasswordEncoder encoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    UserDetailsService accounts(KullaniciRepository users) {
        return email -> {
            var user = users.findByEmail(email.strip())
                    .orElseThrow(() -> new UsernameNotFoundException("Hesap bulunamadı"));
            String role = switch (user.getRol()) {
                case "Koc" -> "KOC";
                case "Ogrenci" -> "OGRENCI";
                default -> throw new UsernameNotFoundException("Rol bulunamadı");
            };
            return User.withUsername(user.getEmail()).password(user.getSifreHash()).roles(role).build();
        };
    }

    @Bean
    SecurityFilterChain web(HttpSecurity http) throws Exception {
        return http.authorizeHttpRequests(auth -> auth
                .requestMatchers("/login", "/css/**", "/fonts/**", "/images/**", "/js/**", "/error").permitAll()
                .requestMatchers("/ogrenciler", "/ogrenciler/**").hasRole("KOC")
                .requestMatchers("/katalog", "/katalog/**", "/denemeler/form", "/denemeler/kaydet", "/denemeler/sil")
                .hasRole("KOC")
                .anyRequest().authenticated())
            .formLogin(form -> form.loginPage("/login").defaultSuccessUrl("/", true).permitAll())
            .logout(logout -> logout.logoutSuccessUrl("/login?logout"))
            .build();
    }
}
