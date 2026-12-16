package com.ykskocluk.studyplan;

import static com.ykskocluk.studyplan.StudentAccess.*;
import java.time.LocalDate;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class PlanService {
    public record Form(int student, Integer id, String title, LocalDate start, LocalDate end, String description) {}
    public record Plan(int id, String title, LocalDate start, LocalDate end, String description) {
        public boolean includes(LocalDate day) {
            return day!=null && !day.isBefore(start) && !day.isAfter(end);
        }
        public List<LocalDate> days() { return start.datesUntil(end.plusDays(1)).toList(); }
        public String dayLabel(LocalDate day) {
            return day.format(java.time.format.DateTimeFormatter.ofPattern("dd.MM EEE",
                    java.util.Locale.forLanguageTag("tr")));
        }
    }

    private final JdbcTemplate db;
    private final StudentAccess access;

    public PlanService(JdbcTemplate db, StudentAccess access) {
        this.db = db;
        this.access = access;
    }

    public List<Plan> list(int student) {
        access.get(student);
        return db.query("""
            SELECT ProgramID,ProgramAdi,BaslangicTarihi,BitisTarihi,Aciklama
            FROM dbo.CalismaProgramlari WHERE OgrenciID=? ORDER BY BaslangicTarihi
            """, (r,i) -> new Plan(r.getInt(1),r.getString(2),r.getDate(3).toLocalDate(),
                r.getDate(4).toLocalDate(),r.getString(5)),student);
    }

    public void save(Form f) {
        access.get(f.student).requireCoach();
        check(f.start!=null && f.end!=null && f.start.getYear()>=1 && f.start.getYear()<=9999
                && f.end.getYear()<=9999 && f.start.plusDays(6).equals(f.end), "Program tam yedi gün olmalı.");
        check(f.title!=null && !f.title.isBlank() && f.title.length()<=100
                && (f.description==null || f.description.length()<=500), "Adı ve açıklamayı kontrol edin.");
        check(db.queryForObject("""
            SELECT COUNT(*) FROM dbo.CalismaProgramlari WITH (UPDLOCK,HOLDLOCK)
            WHERE OgrenciID=? AND ProgramID<>? AND BaslangicTarihi<=? AND BitisTarihi>=?
            """, Integer.class,f.student,f.id==null ? 0 : f.id,f.end,f.start)==0, "Programlar çakışıyor.");
        if (f.id==null) {
            db.update("""
                INSERT dbo.CalismaProgramlari (ProgramAdi,BaslangicTarihi,BitisTarihi,Aciklama,OgrenciID)
                VALUES (?,?,?,?,?)
                """,f.title,f.start,f.end,f.description,f.student);
        } else {
            check(db.queryForObject("""
                SELECT COUNT(*) FROM dbo.Gorevler g WITH (UPDLOCK,HOLDLOCK)
                JOIN dbo.CalismaProgramlari p ON p.ProgramID=g.ProgramID
                WHERE p.OgrenciID=? AND p.ProgramID=? AND g.GorevTarihi NOT BETWEEN ? AND ?
                """,Integer.class,f.student,f.id,f.start,f.end)==0,"Bazı görevler bu aralığın dışında kalıyor.");
            changed(db.update("""
                UPDATE dbo.CalismaProgramlari SET ProgramAdi=?,BaslangicTarihi=?,BitisTarihi=?,Aciklama=?
                WHERE OgrenciID=? AND ProgramID=?
                """,f.title,f.start,f.end,f.description,f.student,f.id));
        }
    }
}
