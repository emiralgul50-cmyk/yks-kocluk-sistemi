package com.ykskocluk.studyplan;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.web.server.ResponseStatusException;

@Repository
public class StudentAccess {
    public record Pair(int student, int coachId, int me, int peer, String name, boolean coach) {
        public void requireCoach() {
            if (!coach) throw denied();
        }
    }

    private final JdbcTemplate db;
    private final SessionEmail session;

    public StudentAccess(JdbcTemplate db, SessionEmail session) {
        this.db = db;
        this.session = session;
    }

    private static final String PAIRS = """
        SELECT o.OgrenciID,k.KocID,u.KullaniciID,v.KullaniciID,v.Ad+' '+v.Soyad,u.Rol
        FROM dbo.Ogrenciler o WITH (HOLDLOCK)
        JOIN dbo.Koclar k WITH (HOLDLOCK) ON k.KocID=o.KocID
        JOIN dbo.Kullanicilar u WITH (HOLDLOCK) ON
            (u.KullaniciID=k.KullaniciID AND u.Rol='Koc') OR
            (u.KullaniciID=o.KullaniciID AND u.Rol='Ogrenci')
        JOIN dbo.Kullanicilar v ON v.KullaniciID=CASE WHEN u.Rol='Koc'
            THEN o.KullaniciID ELSE k.KullaniciID END
        WHERE u.Email=? AND u.KullaniciID<>v.KullaniciID
        """;

    private List<Pair> query(String suffix, Object... args) {
        return db.query(PAIRS + suffix, (r,i) -> new Pair(r.getInt(1), r.getInt(2), r.getInt(3),
                r.getInt(4), r.getString(5), "Koc".equals(r.getString(6))), args);
    }

    public List<Pair> choices() {
        return query(" ORDER BY v.Ad,v.Soyad,o.OgrenciID", session.current());
    }

    public Pair get(int student) {
        return query(" AND o.OgrenciID=?", session.current(), student).stream()
                .findFirst().orElseThrow(StudentAccess::denied);
    }

    public static ResponseStatusException denied() {
        return new ResponseStatusException(HttpStatus.FORBIDDEN);
    }

    public static void check(boolean valid, String reason) {
        if (!valid) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, reason);
    }

    public static void changed(int rows) {
        if (rows != 1) throw denied();
    }
}
