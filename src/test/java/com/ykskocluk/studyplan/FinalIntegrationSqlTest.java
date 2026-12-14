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
class FinalIntegrationSqlTest {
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

    @Autowired com.ykskocluk.notice.NoticeService notices;
    @Autowired com.ykskocluk.catalog.CatalogService subjects;
    @Autowired WeekActions weeks;

    @org.junit.jupiter.api.BeforeEach void isolated() {
        assertEquals("YKS_KoclukDB_Test",db.queryForObject("SELECT DB_NAME()",String.class));
        assertEquals(0,db.queryForObject("SELECT HAS_DBACCESS('YKS_KoclukDB')",Integer.class));
        assertTrue(notices.ready());
    }

    @Test void deliveryAndReadScope() {
        int sid=coach();
        var pair=access.get(sid);
        String key=UUID.randomUUID().toString();
        int before=notices.inbox().unread();
        for(int i=0;i<2;i++) notices.send(pair.me(),key,"Test","Kontrol","/tasks?student="+sid);
        assertEquals(before+1,notices.inbox().unread());
        long id=notices.inbox().items().getFirst().id();
        when(session.current()).thenReturn((String)accounts().get("student"));
        assertFalse(notices.inbox().items().stream().anyMatch(n->n.id()==id));
        assertThrows(ResponseStatusException.class,()->notices.mark(id));
        coach();
        notices.mark(id);
        assertEquals(before,notices.inbox().unread());
        notices.send(pair.me(),key+"2","Test","Kontrol","/tasks?student="+sid);
        notices.mark(0);
        assertEquals(0,notices.inbox().unread());
    }

    @Test void scheduledOnlyOncePerRecipient() {
        int sid=coach();
        var p=access.get(sid);
        var start=db.queryForObject("SELECT DATEADD(minute,15,SYSDATETIME())",java.sql.Timestamp.class)
                .toLocalDateTime().withNano(0);
        meetings.save(new MeetingService.Form(sid,null,"Sesli",start,start.plusMinutes(10),null,null));
        int id=meetings.list(sid).stream().filter(m->m.start().equals(start)).findFirst().orElseThrow().id();
        notices.remind();
        notices.remind();
        var users=db.queryForList("SELECT KullaniciID FROM dbo.Bildirimler WHERE Olay LIKE ?",Integer.class,"soon-"+id+"-%");
        assertEquals(2,users.size());
        assertTrue(users.containsAll(java.util.List.of(p.me(),p.peer())));
    }

    @Test void conflictProducesNoNotice() {
        int sid=coach();
        var f=new MeetingService.Form(sid,null,"Sesli",future.atTime(10,0),future.atTime(11,0),null,null);
        meetings.save(f);
        int count=db.queryForObject("SELECT COUNT(*) FROM dbo.Bildirimler",Integer.class);
        assertThrows(ResponseStatusException.class,()->meetings.save(f));
        assertEquals(count,db.queryForObject("SELECT COUNT(*) FROM dbo.Bildirimler",Integer.class));
    }

    @Test void copyMoveUndoAndWeeklySummary() {
        int sid=coach();
        var p=access.get(sid);
        plans.save(new PlanService.Form(sid,null,"Deneme",future,future.plusDays(6),null));
        int plan=plans.list(sid).getLast().id();
        var k=catalog.topics().getFirst();
        tasks.save(new TaskService.Form(sid,null,plan,k.course(),k.id(),"Kontrol",future,10,20));
        int id=tasks.list(sid).getLast().id();
        when(session.current()).thenReturn((String)accounts().get("student"));
        tasks.complete(sid,id,true);
        coach();
        var change=weeks.apply(sid,plan,id,"move",java.util.List.of(future.plusDays(2)),null,null,null);
        assertEquals(id,change.after().getFirst().id());
        assertEquals(future.plusDays(2),change.after().getFirst().day());
        weeks.undo(change);
        var spread=weeks.apply(sid,plan,id,"daily",java.util.List.of(),null,null,null);
        assertEquals(6,spread.after().size());
        assertTrue(spread.after().stream().noneMatch(TaskService.Task::done));
        var copied=weeks.apply(sid,plan,null,"week",java.util.List.of(),"Yeni",future.plusWeeks(1),future.plusDays(13));
        assertEquals(7,copied.after().size());
        assertTrue(copied.after().stream().allMatch(x->!x.done() && x.id()!=id && copied.plan().includes(x.day())));
        assertEquals(2,db.queryForObject("SELECT COUNT(*) FROM dbo.Bildirimler WHERE KullaniciID=? AND Olay LIKE 'batch-%'",Integer.class,p.peer()));
        weeks.undo(copied);
        weeks.undo(spread);
        assertEquals(2,db.queryForObject("SELECT COUNT(*) FROM dbo.Bildirimler WHERE KullaniciID=? AND Olay LIKE 'batch-%' AND Okundu=1 AND Baslik=N'İşlem geri alındı'",Integer.class,p.peer()));
        assertTrue(tasks.list(sid).stream().anyMatch(x->x.id()==id && x.done() && x.day().equals(future)));
    }

    @Autowired com.ykskocluk.exam.ExamService exams;

    @Test void studentNoticeIncludesNameAndTotal() {
        int sid=coach();
        var student=(String)accounts().get("student");
        when(session.current()).thenReturn(student);
        int course=subjects.courses("TYT","SAY").stream().filter(x->x.name().equals("Türkçe")).findFirst().orElseThrow().id();
        exams.save(sid,null,new com.ykskocluk.exam.ExamService.Form("Kontrol","Test",future,
            com.ykskocluk.exam.ExamType.TYT,java.util.List.of(new com.ykskocluk.exam.ExamResult(course,30,4,6))));
        coach();
        var item=notices.inbox().items().getFirst();
        assertTrue(item.detail().contains(access.get(sid).name()));
        assertTrue(item.detail().contains("29,00"));
        assertEquals("/denemeler?student="+sid+"&type=TYT",item.link());
    }

    @Test void catalogIsRepeatable() {
        coach();
        subjects.addDefaults();
        int previous=subjects.topics().size();
        int inserted=subjects.addTopics();
        assertTrue(inserted>0);
        var first=subjects.topics();
        assertTrue(first.size()>100);
        assertEquals(first.size()-previous,inserted);
        assertEquals(0,subjects.addTopics());
        assertEquals(first,subjects.topics());
        for(String track:java.util.List.of("SAY","EA","SOZ")) {
            assertEquals(80,subjects.courses("AYT",track).stream().mapToInt(c->c.questions()).sum());
            assertEquals(120,subjects.courses("TYT",track).stream().mapToInt(c->c.questions()).sum());
        }
    }
}
