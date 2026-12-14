package com.ykskocluk.exam;

import com.ykskocluk.catalog.CatalogService;
import com.ykskocluk.exam.ExamService.Form;
import com.ykskocluk.studyplan.SessionEmail;
import com.ykskocluk.task.Catalog;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable(named="YKS_TEST_SQL",matches="true")
@SpringBootTest(properties={
    "spring.datasource.url=jdbc:sqlserver://127.0.0.1:1433;databaseName=YKS_KoclukDB_Test;encrypt=true;trustServerCertificate=true",
    "spring.datasource.driver-class-name=com.microsoft.sqlserver.jdbc.SQLServerDriver",
    "spring.datasource.username=${YKS_TEST_USER}",
    "spring.datasource.password=${YKS_TEST_PASSWORD}",
    "spring.jpa.hibernate.ddl-auto=validate"
})
@Transactional
class ExamSqlTest {
    private static final String ECE = "ece@example.invalid";
    private static final String CAN = "can@example.invalid";
    private static final String ADA = "ada@example.invalid";

    @MockitoBean SessionEmail session;
    @Autowired JdbcTemplate db;
    @Autowired ExamService exams;
    @Autowired CatalogService catalog;
    @Autowired Catalog taskCatalog;

    @Test
    void sampleNetsAndStudentScope() {
        when(session.current()).thenReturn(ECE);
        int student = student(ECE);
        assertEquals(List.of("59.50", "68.50"), exams.history(student, ExamType.TYT).stream()
                .map(entry -> entry.net().toPlainString()).toList());
        assertEquals("24.50", exams.history(student, ExamType.AYT).getFirst().net().toPlainString());
        assertStatus(HttpStatus.FORBIDDEN, () -> exams.history(student(CAN), ExamType.TYT));
        assertFalse(exams.editor(student, null, ExamType.TYT).courses().isEmpty());
        assertStatus(HttpStatus.FORBIDDEN, () -> exams.editor(student(CAN), null, ExamType.TYT));
    }

    @Test
    void coachCanCreateEditAndDeleteExamAndCannotAccessAnotherCoachsStudent() {
        when(session.current()).thenReturn(ADA);
        int student = student(ECE);
        int course = catalog.courses("TYT", "SAY").stream().filter(c -> c.name().equals("Türkçe")).findFirst().orElseThrow().id();
        String name = "Deneme " + UUID.randomUUID();
        var day = LocalDate.of(2090, 1, 10);
        var result = new ExamResult(course, 30, 8, 2);
        var form = new Form(name, "Örnek", day, ExamType.TYT, List.of(result));
        exams.save(student, null, form);
        int id = exams.history(student, ExamType.TYT).stream().filter(e -> e.exam().name().equals(name))
                .findFirst().orElseThrow().exam().id();
        assertEquals(result, exams.editor(student, id, null).results().get(course));
        var edited = new Form(name + " güncel", "Örnek", day, ExamType.TYT, List.of(new ExamResult(course, 32, 8, 0)));
        exams.save(student, id, edited);
        assertEquals("30.00", exams.history(student, ExamType.TYT).getLast().net().toPlainString());
        assertStatus(HttpStatus.BAD_REQUEST, () -> exams.save(student, null, edited));
        assertStatus(HttpStatus.BAD_REQUEST, () -> exams.save(student, id,
                new Form(name, "Örnek", day, ExamType.AYT, List.of(result))));
        assertStatus(HttpStatus.BAD_REQUEST, () -> exams.save(student, id,
                new Form(name, "Örnek", day, ExamType.TYT, List.of(result, result))));
        assertStatus(HttpStatus.FORBIDDEN, () -> exams.delete(student(CAN), id));

        String otherCoach = UUID.randomUUID() + "@example.invalid";
        db.update("INSERT dbo.Kullanicilar (Ad,Soyad,Email,SifreHash,Rol) VALUES ('Test','Test',?,'test','Koc')", otherCoach);
        db.update("""
            INSERT dbo.Koclar (KullaniciID,UzmanlikAlani,DeneyimYili)
            SELECT KullaniciID,'Test',1 FROM dbo.Kullanicilar WHERE Email=?
            """, otherCoach);
        when(session.current()).thenReturn(otherCoach);
        assertStatus(HttpStatus.FORBIDDEN, () -> exams.history(student, ExamType.TYT));
        assertStatus(HttpStatus.FORBIDDEN, () -> exams.delete(student, id));

        when(session.current()).thenReturn(ADA);
        assertEquals(ExamType.TYT, exams.delete(student, id));
        assertFalse(exams.history(student, ExamType.TYT).stream().anyMatch(e -> e.exam().id() == id));
    }

    @Test
    void catalogChangesAreVisibleToTaskModuleAndReferencedQuestionCountsAreProtected() {
        when(session.current()).thenReturn(ADA);
        catalog.addDefaults();
        catalog.addDefaults();
        int math = catalog.courses("AYT", "EA").stream().filter(c -> c.name().equals("Matematik"))
                .findFirst().orElseThrow().id();
        assertStatus(HttpStatus.BAD_REQUEST, () -> catalog.updateCourse(math, 30));
        String name = "Fonksiyonlar " + UUID.randomUUID();
        catalog.saveTopic(math, null, name);
        var topic = taskCatalog.topics().stream().filter(t -> t.name().equals(name)).findFirst().orElseThrow();
        assertTrue(taskCatalog.matches(topic.id(), math));
        assertFalse(taskCatalog.matches(topic.id(), -1));
        catalog.saveTopic(math, topic.id(), name + " güncel");
        assertTrue(taskCatalog.topics().stream().anyMatch(t -> t.name().equals(name + " güncel")));
        catalog.deleteTopic(math, topic.id());
        assertFalse(taskCatalog.matches(topic.id(), math));

        var say = catalog.courses("AYT", "SAY");
        var ea = catalog.courses("AYT", "EA");
        var soz = catalog.courses("AYT", "SOZ");
        assertEquals(80, say.stream().mapToInt(CatalogService.Course::questions).sum());
        assertEquals(80, ea.stream().mapToInt(CatalogService.Course::questions).sum());
        assertEquals(80, soz.stream().mapToInt(CatalogService.Course::questions).sum());
    }

    @Test
    void sqlDatePreservesCalendarDatesBeforeTheGregorianCutover() {
        when(session.current()).thenReturn(ADA);
        int student = student(ECE);
        int course = catalog.courses("TYT", "SAY").stream().filter(c -> c.name().equals("Türkçe"))
                .findFirst().orElseThrow().id();
        var day = LocalDate.of(1582, 10, 10);
        String name = "Tarih doğrulaması " + UUID.randomUUID();
        exams.save(student, null, new Form(name, "Örnek", day, ExamType.TYT, List.of(new ExamResult(course, 40, 0, 0))));
        var entry = exams.history(student, ExamType.TYT).stream()
                .filter(e -> e.exam().name().equals(name)).findFirst().orElseThrow();
        assertEquals(day, entry.exam().date());
        assertEquals(day.toString(), db.queryForObject("SELECT CONVERT(char(10),SinavTarihi,23) FROM dbo.Denemeler WHERE DenemeID=?",
                String.class, entry.exam().id()));
    }

    @Test
    void editingMetadataPreservesScoresAfterStudentChangesTrack() {
        when(session.current()).thenReturn(ADA);
        int student = student(ECE);
        var entry = exams.history(student, ExamType.AYT).getFirst();
        var exam = entry.exam();
        db.update("UPDATE dbo.Ogrenciler SET PuanTuru='SOZ' WHERE OgrenciID=?", student);
        assertEquals("Matematik", exams.editor(student, exam.id(), null).archived().getFirst().subject());
        exams.save(student, exam.id(), new Form(exam.name() + " güncel", exam.publisher(), exam.date(),
                exam.type(), List.of()));
        var updated = exams.history(student, ExamType.AYT).getFirst();
        assertEquals(exam.name() + " güncel", updated.exam().name());
        assertEquals(entry.scores(), updated.scores());
    }

    private int student(String email) {
        return db.queryForObject("""
            SELECT o.OgrenciID FROM dbo.Ogrenciler o JOIN dbo.Kullanicilar u ON u.KullaniciID=o.KullaniciID
            WHERE u.Email=?
            """, Integer.class, email);
    }

    private static void assertStatus(HttpStatus status, Runnable action) {
        var exception = assertThrows(ResponseStatusException.class, action::run);
        assertEquals(status, exception.getStatusCode());
    }
}
