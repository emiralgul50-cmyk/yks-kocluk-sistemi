package com.ykskocluk.dashboard;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import java.util.Locale;

public record PanelAccount(String name, String surname, boolean coach, int profileId) {
    public String fullName() { return name + " " + surname; }
    public String initials() {
        return (name.substring(0, 1) + surname.substring(0, 1)).toUpperCase(Locale.forLanguageTag("tr"));
    }

    @Component
    public static class Lookup {
        private final JdbcTemplate db;
        public Lookup(JdbcTemplate db) { this.db = db; }

        public PanelAccount current(Authentication auth) {
            boolean coach = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_KOC"));
            return db.query("""
                    SELECT u.Ad, u.Soyad, k.KocID, o.OgrenciID
                    FROM dbo.Kullanicilar u
                    LEFT JOIN dbo.Koclar k ON k.KullaniciID=u.KullaniciID
                    LEFT JOIN dbo.Ogrenciler o ON o.KullaniciID=u.KullaniciID
                    WHERE u.Email=? AND u.Rol=?
                    """, (rs, i) -> new PanelAccount(rs.getString(1), rs.getString(2), coach,
                        rs.getInt(coach ? 3 : 4)), auth.getName(), coach ? "Koc" : "Ogrenci")
                    .stream().filter(a -> a.profileId() > 0).findFirst()
                    .orElseThrow(() -> new AccessDeniedException("Profil bulunamadı"));
        }
    }
}
