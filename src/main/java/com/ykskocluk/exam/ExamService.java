package com.ykskocluk.exam;

import com.ykskocluk.catalog.CatalogService;
import com.ykskocluk.catalog.CatalogService.Course;
import com.ykskocluk.studyplan.StudentAccess;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.ykskocluk.studyplan.StudentAccess.*;

@Service
@Transactional
public class ExamService {
    public record Exam(int id, String name, String publisher, LocalDate date, ExamType type) {}
    public record Score(int exam, String subject, ExamResult result) {
        public BigDecimal net() { return result.net(); }
    }
    public record Entry(Exam exam, List<Score> scores) {
        public BigDecimal net() {
            return scores.stream().map(Score::net).reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
        }
    }
    public record Form(String name, String publisher, LocalDate date, ExamType type, List<ExamResult> results) {}
    public record Editor(Exam exam, List<Course> courses, Map<Integer, ExamResult> results, List<Score> archived) {}

    private static final RowMapper<Exam> EXAM = (r,i) -> new Exam(r.getInt("DenemeID"), r.getString("DenemeAdi"),
            r.getString("YayinAdi"), LocalDate.parse(r.getString("SinavTarihi")), ExamType.valueOf(r.getString("DenemeTuru")));

    private final com.ykskocluk.notice.NoticeService notices;
    private final JdbcTemplate db;
    private final StudentAccess access;
    private final CatalogService catalog;

    public ExamService(JdbcTemplate db, StudentAccess access, CatalogService catalog,
            com.ykskocluk.notice.NoticeService notices) {
        this.notices=notices;
        this.db = db;
        this.access = access;
        this.catalog = catalog;
    }

    public List<Entry> history(int student, ExamType type) {
        access.get(student);
        var exams = db.query("""
            SELECT DenemeID,DenemeAdi,YayinAdi,CONVERT(char(10),SinavTarihi,23) AS SinavTarihi,DenemeTuru
            FROM dbo.Denemeler WITH (HOLDLOCK) WHERE OgrenciID=? AND DenemeTuru=? ORDER BY SinavTarihi,DenemeID
            """, EXAM, student, type.name());
        var byExam = scores(student, type, null).stream().collect(Collectors.groupingBy(Score::exam));
        return exams.stream().map(exam -> new Entry(exam, byExam.getOrDefault(exam.id, List.of()))).toList();
    }

    public Editor editor(int student, Integer id, ExamType type) {
        access.get(student);
        Exam exam = id == null ? new Exam(0, "", "", LocalDate.now(), type == null ? ExamType.TYT : type)
                : getExam(student, id);
        ExamType selected = type == null ? exam.type : type;
        var saved = id == null || selected != exam.type ? List.<Score>of() : scores(student, exam.type, id);
        var results = saved.stream().map(Score::result)
                .collect(Collectors.toMap(ExamResult::course, Function.identity()));
        var courses = courses(student, selected);
        var eligible = courses.stream().map(Course::id).collect(Collectors.toSet());
        var archived = saved.stream().filter(score -> !eligible.contains(score.result.course())).toList();
        return new Editor(new Exam(exam.id, exam.name, exam.publisher, exam.date, selected), courses, results, archived);
    }

    public void save(int student, Integer id, Form form) {
        var actor=access.get(student);
        lockStudent(student);
        Exam previous = id == null ? null : getExam(student, id);
        check(form.type != null && form.date != null && form.date.getYear() >= 1 && form.date.getYear() <= 9999,
                "Geçerli bir sınav türü ve tarih seçin.");
        String name = required(form.name, "Deneme adı");
        String publisher = required(form.publisher, "Yayınevi");
        var allowed = courses(student, form.type).stream().collect(Collectors.toMap(Course::id, Function.identity()));
        List<ExamResult> results = new java.util.ArrayList<>();
        Set<Integer> seen = new HashSet<>();
        for (ExamResult result : form.results == null ? List.<ExamResult>of() : form.results) {
            check(result != null && seen.add(result.course()), "Aynı ders bir denemede yalnızca bir kez girilebilir.");
            Course course = allowed.get(result.course());
            check(course != null, "Ders, sınav türü ve öğrencinin alanıyla uyumlu olmalı.");
            results.add(result.calculate(course.questions()));
        }
        var scored = results.stream().filter(result -> !result.empty()).toList();
        boolean sameType = previous != null && previous.type == form.type;
        check(!scored.isEmpty() || (sameType && scores(student, form.type, id).stream()
                .anyMatch(score -> !seen.contains(score.result.course()))), "En az bir ders sonucu girin.");
        // ISO date parameters avoid the JDBC driver's legacy calendar conversion.
        String date = form.date.toString();
        check(db.queryForObject("""
            SELECT COUNT(*) FROM dbo.Denemeler WHERE OgrenciID=? AND DenemeID<>? AND DenemeTuru=?
              AND SinavTarihi=CONVERT(date,?,23) AND DenemeAdi=? AND YayinAdi=?
            """, Integer.class, student, id == null ? 0 : id, form.type.name(), date, name, publisher) == 0,
                "Bu öğrenci için aynı deneme zaten kayıtlı.");
        int exam;
        if (id == null) {
            exam = db.queryForObject("""
                SET NOCOUNT ON;
                DECLARE @ids table (id int);
                INSERT dbo.Denemeler (OgrenciID,DenemeAdi,DenemeTuru,YayinAdi,SinavTarihi)
                OUTPUT INSERTED.DenemeID INTO @ids VALUES (?,?,?,?,CONVERT(date,?,23));
                SET NOCOUNT OFF;
                SELECT id FROM @ids;
                """, Integer.class, student, name, form.type.name(), publisher, date);
        } else {
            exam = id;
            if (sameType) {
                db.batchUpdate("DELETE FROM dbo.DenemeSonuclari WHERE DenemeID=? AND DersID=?",
                        seen.stream().map(course -> new Object[]{exam, course}).toList());
            } else {
                db.update("DELETE FROM dbo.DenemeSonuclari WHERE DenemeID=?", exam);
            }
            changed(db.update("""
                UPDATE dbo.Denemeler SET DenemeAdi=?,DenemeTuru=?,YayinAdi=?,SinavTarihi=CONVERT(date,?,23)
                WHERE DenemeID=? AND OgrenciID=?
                """, name, form.type.name(), publisher, date, exam, student));
        }
        db.batchUpdate("""
            INSERT dbo.DenemeSonuclari (DenemeID,DersID,DogruSayisi,YanlisSayisi,BosSayisi) VALUES (?,?,?,?,?)
            """, scored.stream().map(r -> new Object[]{exam, r.course(), r.correct(), r.wrong(), r.blank()}).toList());
        if(id==null && !actor.coach()) {
            String who=db.queryForObject("SELECT Ad+' '+Soyad FROM dbo.Kullanicilar WHERE KullaniciID=?",String.class,actor.me());
            var net=scored.stream().map(ExamResult::net).reduce(BigDecimal.ZERO,BigDecimal::add);
            notices.send(actor.peer(),"exam-"+exam,"Yeni deneme",String.format(java.util.Locale.forLanguageTag("tr"),
                    "%s, %s adlı %s deneme sonucunu ekledi. Toplam net: %.2f",who,name,form.type,net),
                    "/denemeler?student="+student+"&type="+form.type);
        }
    }

    public ExamType delete(int student, int id) {
        access.get(student).requireCoach();
        lockStudent(student);
        Exam exam = getExam(student, id);
        db.update("DELETE FROM dbo.DenemeSonuclari WHERE DenemeID=?", id);
        changed(db.update("DELETE FROM dbo.Denemeler WHERE DenemeID=? AND OgrenciID=?", id, student));
        return exam.type;
    }

    private void lockStudent(int student) {
        db.queryForObject("SELECT OgrenciID FROM dbo.Ogrenciler WITH (UPDLOCK,HOLDLOCK) WHERE OgrenciID=?",
                Integer.class, student);
    }

    private List<Course> courses(int student, ExamType type) {
        String track = db.queryForObject("SELECT PuanTuru FROM dbo.Ogrenciler WHERE OgrenciID=?", String.class, student);
        var order = List.of("Türkçe","Sosyal Bilimler","Temel Matematik","Fen Bilimleri");
        return catalog.courses(type.name(), track).stream().sorted(java.util.Comparator.comparingInt(c ->
                type == ExamType.AYT ? ("Matematik".equals(c.name()) ? 0 : 1) :
                (order.contains(c.name()) ? order.indexOf(c.name()) : 4))).toList();
    }

    private Exam getExam(int student, int id) {
        return db.query("""
            SELECT DenemeID,DenemeAdi,YayinAdi,CONVERT(char(10),SinavTarihi,23) AS SinavTarihi,DenemeTuru
            FROM dbo.Denemeler WITH (HOLDLOCK)
            WHERE OgrenciID=? AND DenemeID=?
            """, EXAM, student, id).stream().findFirst().orElseThrow(StudentAccess::denied);
    }

    private List<Score> scores(int student, ExamType type, Integer exam) {
        String condition = exam == null ? "" : " AND d.DenemeID=?";
        Object[] args = exam == null ? new Object[]{student, type.name()} : new Object[]{student, type.name(), exam};
        return db.query("""
            SELECT d.DenemeID,r.DersID,r.DersAdi,s.DogruSayisi,s.YanlisSayisi,s.BosSayisi
            FROM dbo.DenemeSonuclari s JOIN dbo.Dersler r ON r.DersID=s.DersID
            JOIN dbo.Denemeler d ON d.DenemeID=s.DenemeID
            WHERE d.OgrenciID=? AND d.DenemeTuru=?
            """ + condition + " ORDER BY r.DersAdi,r.DersID", (r,i) -> new Score(r.getInt(1), r.getString(3),
                new ExamResult(r.getInt(2), r.getInt(4), r.getInt(5), r.getInt(6))), args);
    }

    private static String required(String value, String label) {
        check(value != null && !value.isBlank() && value.strip().length() <= 100, label + " 1–100 karakter olmalı.");
        return value.strip();
    }
}
