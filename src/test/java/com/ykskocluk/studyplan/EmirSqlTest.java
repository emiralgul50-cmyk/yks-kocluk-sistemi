package com.ykskocluk.studyplan;

import com.ykskocluk.meeting.MeetingService;
import com.ykskocluk.message.MessageService;
import com.ykskocluk.task.*;
import java.time.*;
import java.util.UUID;
import java.util.concurrent.*;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;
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
class EmirSqlTest {
    @MockitoBean SessionEmail session;
    @Autowired JdbcTemplate db;
    @Autowired StudentAccess access;
    @Autowired MeetingService meetings;
    @Autowired MessageService messages;
    @Autowired PlanService plans;
    @Autowired TaskService tasks;
    @Autowired Catalog catalog;

    @Autowired PlatformTransactionManager manager;
    private final LocalDate future = LocalDate.of(2098,1,6);

    private java.util.Map<String,Object> accounts() {
        return db.queryForMap("""
            SELECT TOP 1 o.OgrenciID AS sid,c.Email AS coach,s.Email AS student
            FROM dbo.Ogrenciler o JOIN dbo.Koclar k ON k.KocID=o.KocID
            JOIN dbo.Kullanicilar c ON c.KullaniciID=k.KullaniciID
            JOIN dbo.Kullanicilar s ON s.KullaniciID=o.KullaniciID ORDER BY o.OgrenciID
            """);
    }

    private int coach() {
        var users = accounts();
        when(session.current()).thenReturn((String) users.get("coach"));
        return (Integer) users.get("sid");
    }

    private MeetingService.Form slot(int sid, Integer id, int hour) {
        return new MeetingService.Form(sid,id,"Sesli",future.atTime(hour,0),
                future.atTime(hour+1,0),null,"Çalışma görüşmesi");
    }

    private PlanService.Form week(int sid, Integer id, int offset) {
        return new PlanService.Form(sid,id,"Öğrenci çalışma haftası",
                future.plusDays(offset),future.plusDays(offset+6),null);
    }

    @Test void editTouchCancelAndOverlap() {
        int sid = coach();
        meetings.save(slot(sid,null,9));
        int id = meetings.list(sid).stream().filter(m -> m.start().equals(future.atTime(9,0))
                && m.status().equals("Planlandi")).findFirst().orElseThrow().id();
        meetings.save(slot(sid,id,9));
        meetings.save(slot(sid,null,10));
        meetings.update(sid,id,"cancel",null);
        meetings.save(slot(sid,null,9));
        assertThrows(ResponseStatusException.class, () -> meetings.save(slot(sid,null,9)));
    }

    @Test void coachConflictAcrossStudents() {
        coach();
        var students = access.choices();
        org.junit.jupiter.api.Assumptions.assumeTrue(students.size()>=2,"Koçun iki öğrencisi gerekiyor");
        meetings.save(slot(students.get(0).student(),null,9));
        assertThrows(ResponseStatusException.class, () -> meetings.save(slot(students.get(1).student(),null,9)));
    }

    @Test void inclusiveWeekBoundaryOnEdit() {
        int sid = coach();
        plans.save(week(sid,null,0));
        int id = plans.list(sid).stream().filter(p -> p.start().equals(future)).findFirst().orElseThrow().id();
        plans.save(week(sid,id,0));
        plans.save(week(sid,null,7));
        assertThrows(ResponseStatusException.class, () -> plans.save(week(sid,id,1)));
    }

    @Test void cannotMoveWeekPastTask() {
        int sid = coach();
        plans.save(week(sid,null,0));
        int id = plans.list(sid).stream().filter(p -> p.start().equals(future)).findFirst().orElseThrow().id();
        var topic = catalog.topics().getFirst();
        tasks.save(new TaskService.Form(sid,null,id,topic.course(),topic.id(),"Türkçe",future,0,0));
        assertThrows(ResponseStatusException.class, () -> plans.save(week(sid,id,1)));
    }

    @Test void concurrentMeeting() throws Exception {
        int sid = coach();
        meetings.save(slot(sid,null,9));
        assertBlocked(() -> meetings.save(slot(sid,null,9)));
    }

    @Test void concurrentIntersectingWeeks() throws Exception {
        int sid = coach();
        plans.save(week(sid,null,0));
        assertBlocked(() -> plans.save(week(sid,null,3)));
    }

    // The first transaction remains open on the test thread. The other session
    // must time out in the range check, before INSERT. Never commit either one.
    private void assertBlocked(Runnable contender) throws Exception {
        int owner = db.queryForObject("SELECT @@SPID",Integer.class);
        try (var pool = Executors.newSingleThreadExecutor()) {
            var attempt = pool.submit(() -> new TransactionTemplate(manager).executeWithoutResult(tx -> {
                tx.setRollbackOnly();
                assertNotEquals(owner,db.queryForObject("SELECT @@SPID",Integer.class));
                int original = db.queryForObject("SELECT @@LOCK_TIMEOUT",Integer.class);
                db.execute("SET LOCK_TIMEOUT 1500");
                try {
                    var failure = assertThrows(org.springframework.dao.DataAccessException.class,contender::run);
                    var sql = assertInstanceOf(java.sql.SQLException.class,failure.getMostSpecificCause());
                    assertEquals(1222,sql.getErrorCode());
                    assertTrue(failure.getMessage().contains("UPDLOCK"),failure::getMessage);
                } finally {
                    db.execute("SET LOCK_TIMEOUT " + original);
                }
            }));
            attempt.get(20,TimeUnit.SECONDS);
        }
    }

    @Test void roundTripWithRollback() {
        var users = accounts();
        int sid = (Integer) users.get("sid");
        when(session.current()).thenReturn((String) users.get("coach"));
        var pair = access.get(sid);
        var tag = "Öğrenci çalışması İıŞşĞğ " + UUID.randomUUID();
        var day = LocalDate.of(2098,1,6);
        plans.save(new PlanService.Form(sid,null,tag,day,day.plusDays(6),null));
        int plan = plans.list(sid).stream().filter(p -> tag.equals(p.title())).findFirst().orElseThrow().id();
        var topic = catalog.topics().getFirst();
        tasks.save(new TaskService.Form(sid,null,plan,topic.course(),topic.id(),tag,day,30,40));
        int id = tasks.list(sid).stream().filter(t -> t.plan()==plan).findFirst().orElseThrow().id();
        meetings.save(new MeetingService.Form(sid,null,"Sesli",day.atTime(9,0),day.atTime(10,0),null,tag));
        assertTrue(meetings.list(sid).stream().anyMatch(m -> tag.equals(m.note())));
        messages.send(sid,pair.peer(),tag);
        when(session.current()).thenReturn((String) users.get("student"));
        var message = messages.history(sid).stream().filter(m -> tag.equals(m.body())).findFirst().orElseThrow();
        assertFalse(message.mine());
        assertFalse(message.seen());
        tasks.complete(sid,id,true);
        assertNotNull(db.queryForObject("SELECT TamamlanmaZamani FROM dbo.Gorevler WHERE GorevID=?",
                LocalDateTime.class,id));
        tasks.complete(sid,id,false);
        assertNull(db.queryForObject("SELECT TamamlanmaZamani FROM dbo.Gorevler WHERE GorevID=?",
                LocalDateTime.class,id));
    }
}
