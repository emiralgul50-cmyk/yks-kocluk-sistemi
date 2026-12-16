package com.ykskocluk.student;

import com.ykskocluk.dashboard.PanelAccount;
import org.springframework.jdbc.core.JdbcTemplate;
import com.ykskocluk.student.repository.*;
import com.ykskocluk.user.repository.*;
import jakarta.validation.constraints.*;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Locale;

@Service
public class StudentRegistration {
    public record Form(
            @NotBlank @Size(max=50) String firstName,
            @NotBlank @Size(max=50) String lastName,
            @NotBlank @Email @Size(max=100) @Pattern(regexp="[!-~]+") String email,
            @NotNull @Past @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate birthDate,
            @NotNull @Pattern(regexp="9|10|11|12|Mezun") String grade,
            @NotNull @Positive Integer schoolId,
            @NotNull @Pattern(regexp="SAY|EA|SOZ") String scoreType,
            @NotBlank @Size(max=100) String university,
            @NotBlank @Size(max=100) String department,
            @NotNull @Positive Integer rank) {
        public Form {
            if (email != null) email = email.strip().toLowerCase(Locale.ROOT);
        }
    }

    private final KullaniciRepository users;
    private final JdbcTemplate db;
    private final OkulRepository schools;
    private final PasswordEncoder passwords;

    StudentRegistration(KullaniciRepository users, JdbcTemplate db,
                        OkulRepository schools, PasswordEncoder passwords) {
        this.users = users;
        this.db = db;
        this.schools = schools;
        this.passwords = passwords;
    }

    @Transactional
    public void create(PanelAccount coach, Form form, String password) {
        if (!coach.coach()) throw new AccessDeniedException("Koç hesabı gerekiyor.");
        var school = schools.findById(form.schoolId())
                .orElseThrow(() -> new InvalidRegistration("Listeden geçerli bir okul seçin."));
        if (users.existsByEmail(form.email())) {
            throw new InvalidRegistration("Bu e-posta adresiyle zaten bir hesap var.");
        }
        db.update("""
                INSERT INTO Kullanicilar (Ad, Soyad, Email, SifreHash, Rol)
                VALUES (?, ?, ?, ?, 'Ogrenci')
                """, form.firstName().strip(), form.lastName().strip(), form.email(), passwords.encode(password));
        int inserted = db.update("""
                INSERT INTO Ogrenciler (KullaniciID, KocID, OkulID, DogumTarihi, Sinif,
                                        PuanTuru, HedefUniversite, HedefBolum, HedefSiralama)
                SELECT KullaniciID, ?, ?, ?, ?, ?, ?, ?, ?
                FROM Kullanicilar WHERE Email = ? AND Rol = 'Ogrenci'
                """, coach.profileId(), school.getOkulID(), form.birthDate(), form.grade(), form.scoreType(),
                form.university().strip(), form.department().strip(), form.rank(), form.email());
        if (inserted != 1) throw new InvalidRegistration("Öğrenci profili oluşturulamadı.");
    }

    static class InvalidRegistration extends RuntimeException {
        InvalidRegistration(String message) { super(message); }
    }
}
