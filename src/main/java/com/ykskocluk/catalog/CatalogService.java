package com.ykskocluk.catalog;

import com.ykskocluk.studyplan.SessionEmail;
import com.ykskocluk.task.Catalog;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static com.ykskocluk.studyplan.StudentAccess.*;

@Repository
@Transactional
public class CatalogService implements Catalog {
    public record Course(int id, String name, String type, int questions) {}

    private final JdbcTemplate db;
    private final SessionEmail session;

    public CatalogService(JdbcTemplate db, SessionEmail session) {
        this.db = db;
        this.session = session;
    }

    public List<Course> courses(String type, String track) {
        return courses().stream().filter(c -> c.type.equals(type) && Subject.allows(type, c.name, track)).toList();
    }

    public List<Course> courses() {
        return db.query("""
            SELECT DersID,DersAdi,SinavTuru,SoruSayisi FROM dbo.Dersler WITH (HOLDLOCK)
            ORDER BY SinavTuru,DersAdi
            """, (r,i) -> new Course(r.getInt(1),r.getString(2),r.getString(3),r.getInt(4)));
    }

    @Override
    public List<Topic> topics() {
        return db.query("""
            SELECT k.KonuID,d.DersID,d.SinavTuru+' '+d.DersAdi,k.KonuAdi
            FROM dbo.Konular k JOIN dbo.Dersler d ON d.DersID=k.DersID
            ORDER BY d.SinavTuru,d.DersAdi,k.KonuAdi
            """, (r,i) -> new Topic(r.getInt(1),r.getInt(2),r.getString(3),r.getString(4))).stream()
                .sorted(java.util.Comparator.comparingInt(x->StandardTopics.rank(x.subject(),x.name()))).toList();
    }

    @Override
    public boolean matches(int topic, int course) {
        return db.queryForObject("SELECT COUNT(*) FROM dbo.Konular WITH (HOLDLOCK) WHERE KonuID=? AND DersID=?",
                Integer.class, topic, course) == 1;
    }

    public void requireCoach() {
        if (db.queryForObject("""
            SELECT COUNT(*) FROM dbo.Kullanicilar u JOIN dbo.Koclar k ON k.KullaniciID=u.KullaniciID
            WHERE u.Email=? AND u.Rol='Koc'
            """, Integer.class, session.current()) != 1) throw denied();
    }

    public void addDefaults() {
        requireCoach();
        for (Subject subject : Subject.values()) insertCourse(subject, subject.questions());
    }

    public void addCourse(Subject subject, int questions) {
        requireCoach();
        check(subject != null && questions > 0, "Dersi seçin ve pozitif bir soru sayısı girin.");
        check(insertCourse(subject, questions) == 1, "Bu ders zaten katalogda var.");
    }

    private int insertCourse(Subject subject, int questions) {
        return db.update("""
            INSERT dbo.Dersler (DersAdi,SinavTuru,SoruSayisi)
            SELECT ?,?,? WHERE NOT EXISTS (SELECT 1 FROM dbo.Dersler WITH (UPDLOCK,HOLDLOCK)
                WHERE DersAdi=? AND SinavTuru=?)
            """, subject.label(), subject.type(), questions, subject.label(), subject.type());
    }

    public void updateCourse(int id, int questions) {
        requireCoach();
        check(questions > 0, "Soru sayısı pozitif olmalı.");
        check(db.queryForObject("""
            SELECT COUNT(*) FROM dbo.DenemeSonuclari WHERE DersID=?
              AND CAST(DogruSayisi AS bigint)+YanlisSayisi+BosSayisi<>?
            """, Integer.class, id, questions) == 0, "Kayıtlı deneme sonuçları bu soru sayısıyla uyuşmuyor.");
        changed(db.update("UPDATE dbo.Dersler SET SoruSayisi=? WHERE DersID=?", questions, id));
    }

    public int addTopics() {
        int added=0;
        requireCoach();
        for(var c:courses()) for(String topic:StandardTopics.of(c.type+" "+c.name)) {
            added+=db.update("""
                INSERT dbo.Konular(DersID,KonuAdi)
                SELECT ?,? WHERE NOT EXISTS(SELECT 1 FROM dbo.Konular WITH(UPDLOCK,HOLDLOCK)
                    WHERE DersID=? AND LTRIM(RTRIM(KonuAdi)) COLLATE Turkish_100_CI_AS=?)
                """,c.id,topic,c.id,topic);
        }
        return added;
    }

    public void deleteCourse(int id) {
        requireCoach();
        check(db.queryForObject("SELECT (SELECT COUNT(*) FROM dbo.Konular WHERE DersID=?)+(SELECT COUNT(*) FROM dbo.DenemeSonuclari WHERE DersID=?)",Integer.class,id,id)==0,"Ders kullanımda.");
        changed(db.update("DELETE FROM dbo.Dersler WHERE DersID=?", id));
    }

    public void saveTopic(int course, Integer id, String name) {
        requireCoach();
        check(name != null && !name.isBlank() && name.strip().length() <= 100, "Konu adı 1–100 karakter olmalı.");
        check(db.queryForObject("SELECT COUNT(*) FROM dbo.Dersler WITH (HOLDLOCK) WHERE DersID=?",
                Integer.class, course) == 1, "Ders bulunamadı.");
        if (id == null) {
            db.update("INSERT dbo.Konular (DersID,KonuAdi) VALUES (?,?)", course, name.strip());
        } else {
            changed(db.update("UPDATE dbo.Konular SET KonuAdi=? WHERE KonuID=? AND DersID=?", name.strip(), id, course));
        }
    }

    public void deleteTopic(int course, int id) {
        requireCoach();
        check(db.queryForObject("SELECT COUNT(*) FROM dbo.Gorevler WHERE KonuID=?",Integer.class,id)==0,"Konu görevlerde kullanılıyor.");
        changed(db.update("DELETE FROM dbo.Konular WHERE KonuID=? AND DersID=?", id, course));
    }
}
