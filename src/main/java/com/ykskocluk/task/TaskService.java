package com.ykskocluk.task;

import com.ykskocluk.studyplan.StudentAccess;
import static com.ykskocluk.studyplan.StudentAccess.*;
import java.time.*;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class TaskService {
    public record Form(int student, Integer id, int plan, int course, int topic, String title,
                       LocalDate day, int questions, int minutes) {}
    public record Task(int id, int plan, int course, int topic, String title, LocalDate day,
                       int questions, int minutes, boolean done, String subject, String unit) {}

    private final com.ykskocluk.notice.NoticeService notices;
    private final JdbcTemplate db;
    private final StudentAccess access;
    private final Catalog catalog;

    public TaskService(JdbcTemplate db, StudentAccess access, Catalog catalog,
            com.ykskocluk.notice.NoticeService notices) {
        this.notices=notices;
        this.db = db;
        this.access = access;
        this.catalog = catalog;
    }

    public List<Task> list(int student) {
        access.get(student);
        return db.query("""
            SELECT g.GorevID,p.ProgramID,d.DersID,k.KonuID,g.GorevAdi,g.GorevTarihi,
                g.HedefSoruSayisi,g.HedefSureDakika,g.TamamlandiMi,d.SinavTuru+' '+d.DersAdi,k.KonuAdi
            FROM dbo.Gorevler g JOIN dbo.CalismaProgramlari p ON g.ProgramID=p.ProgramID
            JOIN dbo.Konular k ON k.KonuID=g.KonuID JOIN dbo.Dersler d ON d.DersID=k.DersID
            WHERE p.OgrenciID=? ORDER BY g.GorevTarihi,g.GorevID
            """, (r,i) -> new Task(r.getInt(1),r.getInt(2),r.getInt(3),r.getInt(4),r.getString(5),
                r.getDate(6).toLocalDate(),r.getInt(7),r.getInt(8),r.getBoolean(9),
                r.getString(10),r.getString(11)),student);
    }

    public void save(Form f) {
        var actor=access.get(f.student);
        actor.requireCoach();
        check(f.title!=null && !f.title.isBlank() && f.title.length()<=100, "Görev adı girin.");
        check(f.questions>=0 && f.minutes>=0, "Hedefler negatif olamaz.");
        check(catalog.matches(f.topic,f.course), "Konu seçilen derse ait olmalı.");
        check(f.day!=null && f.day.getYear()>=1 && f.day.getYear()<=9999 && db.queryForObject("""
            SELECT COUNT(*) FROM dbo.CalismaProgramlari WITH (UPDLOCK,HOLDLOCK)
            WHERE ProgramID=? AND OgrenciID=? AND ? BETWEEN BaslangicTarihi AND BitisTarihi
            """,Integer.class,f.plan,f.student,f.day)==1,"Programı ve görev tarihini kontrol edin.");
        if (f.id==null) {
            db.update("""
                INSERT dbo.Gorevler (KonuID,GorevAdi,GorevTarihi,HedefSoruSayisi,HedefSureDakika,ProgramID)
                VALUES (?,?,?,?,?,?)
                """,f.topic,f.title,f.day,f.questions,f.minutes,f.plan);
            notices.send(actor.peer(),"task-"+java.util.UUID.randomUUID(),"Yeni görev",f.title,
                    "/tasks?student="+f.student+"&plan="+f.plan);
        } else {
            changed(db.update("""
                UPDATE dbo.Gorevler SET KonuID=?,GorevAdi=?,GorevTarihi=?,HedefSoruSayisi=?,HedefSureDakika=?
                WHERE ProgramID=? AND GorevID=?
                """,f.topic,f.title,f.day,f.questions,f.minutes,f.plan,f.id));
        }
    }

    public void removeSelected(int student,List<Integer> ids) {
        access.get(student).requireCoach();
        check(!ids.isEmpty() && ids.size()<=100,"1–100 görev seçin.");
        for(int id:ids.stream().distinct().sorted().toList()) delete(student,id);
    }

    public void delete(int student, int id) {
        access.get(student).requireCoach();
        changed(db.update("""
            DELETE g FROM dbo.Gorevler g JOIN dbo.CalismaProgramlari p ON p.ProgramID=g.ProgramID
            WHERE p.OgrenciID=? AND g.GorevID=?
            """,student,id));
    }

    public void complete(int student, int id, boolean done) {
        if (access.get(student).coach()) throw denied();
        changed(db.update("""
            UPDATE g SET TamamlandiMi=?,TamamlanmaZamani=CASE WHEN ?=1 THEN SYSDATETIME() ELSE NULL END
            FROM dbo.Gorevler g JOIN dbo.CalismaProgramlari p ON p.ProgramID=g.ProgramID
            WHERE p.OgrenciID=? AND g.GorevID=? AND g.TamamlandiMi<>?
            """,done,done,student,id,done));
    }
}
