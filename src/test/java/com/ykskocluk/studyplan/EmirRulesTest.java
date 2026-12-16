package com.ykskocluk.studyplan;

import com.ykskocluk.meeting.MeetingService;
import com.ykskocluk.message.MessageService;
import com.ykskocluk.task.*;
import java.time.*;
import org.junit.jupiter.api.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EmirRulesTest {
    @Test void bulkDeleteRequiresOwnerAndCoach(){
        student();
        assertThrows(ResponseStatusException.class,()->tasks.removeSelected(1,java.util.List.of(8)));
        assertThrows(ResponseStatusException.class,()->tasks.removeSelected(2,java.util.List.of(8)));
        verifyNoInteractions(db);
    }

    @Test void noAuthentication() {
        rejects(() -> new SecurityEmail().current());
    }

    @Test
    void defaultUserHasNoAccess() {
        // Set up explicitly because this unit test runs without a Spring context.
        var context = org.springframework.security.core.context.SecurityContextHolder.getContext();
        try {
            context.setAuthentication(new org.springframework.security.authentication.TestingAuthenticationToken(
                    "user", null, "ROLE_USER"));
            rejects(() -> new SecurityEmail().current());
        } finally {
            org.springframework.security.core.context.SecurityContextHolder.clearContext();
        }
    }

    final JdbcTemplate db = mock(JdbcTemplate.class);
    final StudentAccess access = mock(StudentAccess.class);
    final Catalog catalog = mock(Catalog.class);
    final com.ykskocluk.notice.NoticeService notices=mock(com.ykskocluk.notice.NoticeService.class);
    final MeetingService meetings = new MeetingService(db,access,notices);
    final MessageService messages = new MessageService(db,access);
    final PlanService plans = new PlanService(db,access);
    final TaskService tasks = new TaskService(db,access,catalog,notices);
    final LocalDate day = LocalDate.of(2026,12,7);
    final LocalDateTime start = day.atTime(9,0);

    @BeforeEach void setup() {
        when(access.get(1)).thenReturn(new StudentAccess.Pair(1,2,3,4,"Ece",true));
        when(access.get(2)).thenThrow(StudentAccess.denied());
        when(catalog.matches(5,6)).thenReturn(true);
        counts(0);
    }

    void counts(int result) {
        when(db.queryForObject(anyString(),eq(Integer.class),any(Object[].class))).thenReturn(result);
    }

    void student() {
        when(access.get(1)).thenReturn(new StudentAccess.Pair(1,2,4,3,"Koç",false));
    }

    void rejects(Runnable action) {
        assertThrows(ResponseStatusException.class,action::run);
    }

    MeetingService.Form meeting(int minutes,String link) {
        return new MeetingService.Form(1,null,"Goruntulu",start,start.plusMinutes(minutes),link,null);
    }

    @Test void validMeeting() {
        meetings.save(meeting(30,"https://zoom.us/j/123"));
        verify(db).update(contains("INSERT dbo.Gorusmeler"),eq("Goruntulu"),eq(start),eq(start.plusMinutes(30)),
                eq("https://zoom.us/j/123"),isNull(),eq(1),eq(2));
    }

    @Test void voiceHasNoLink() {
        meetings.save(new MeetingService.Form(1,null,"Sesli",start,start.plusHours(1),"https://zoom.us",""));
        verify(db).update(anyString(),eq("Sesli"),eq(start),eq(start.plusHours(1)),isNull(),eq(""),eq(1),eq(2));
    }

    @Test void invalidTime() { rejects(() -> meetings.save(meeting(0,"https://zoom.us"))); }
    @Test void invalidLink() {
        for (String link : new String[]{null,"https://","http://zoom.us","javascript:alert(1)",
                "https://zoom.us.example.org","https://user@zoom.us","https://zoom.us:8080",
                "https://fakezoom.us","https://example.org"})
            rejects(() -> meetings.save(meeting(30,link)));
    }
    @Test void zoomSubdomainAndEditing() {
        when(db.update(anyString(),any(Object[].class))).thenReturn(1);
        meetings.save(new MeetingService.Form(1,12,"Goruntulu",start,start.plusMinutes(10),
                "https://us02web.zoom.us/j/123?pwd=x","Öğrenci"));
        verify(db).queryForObject(contains("GorusmeID<>?"),eq(Integer.class),
                eq(2),eq(1),eq(12),eq(start.plusMinutes(10)),eq(start));
        verify(db).update(contains("AND KocID=? AND GorusmeID=?"),any(Object[].class));
    }
    @Test void outOfSqlRange() {
        var yearZero = day.withYear(0);
        rejects(() -> plans.save(new PlanService.Form(1,null,"Test",yearZero,yearZero.plusDays(6),null)));
        rejects(() -> meetings.save(new MeetingService.Form(1,null,"Sesli",start.withYear(0),start,null,null)));
    }
    @Test void zeroLengthAfterRounding() {
        rejects(() -> meetings.save(new MeetingService.Form(1,null,"Sesli",start,start.plusNanos(1),null,null)));
    }
    @Test void foreignCoach() {
        rejects(() -> meetings.update(2,1,"note","x"));
        rejects(() -> tasks.delete(2,1));
        rejects(() -> plans.list(2));
        rejects(() -> messages.read(2,5));
        verifyNoInteractions(db);
    }
    @Test void studentCannotManagePlansOrChangeTargets() {
        student();
        rejects(() -> plans.save(plan(null,7)));
        rejects(() -> plans.save(plan(8,7)));
        rejects(() -> tasks.save(new TaskService.Form(1,9,8,6,5,"Test",day,0,0)));
        verifyNoInteractions(db);
    }
    @Test void editingAnotherStudentsRecordsFails() {
        rejects(() -> meetings.update(1,99,"finish",null));
        rejects(() -> plans.save(plan(99,7)));
        counts(1);
        rejects(() -> tasks.save(new TaskService.Form(1,99,8,6,5,"Test",day,0,0)));
        verify(db).update(contains("WHERE OgrenciID=? AND ProgramID=?"),any(Object[].class));
        verify(db).update(contains("WHERE ProgramID=? AND GorevID=?"),any(Object[].class));
    }
    @Test void readOnlyIncoming() {
        messages.read(1,10);
        verify(db).update(contains("AliciID=? AND GonderenID=?"),eq(3),eq(4),eq(10));
    }
    @Test void invisibleMessage() {
        rejects(() -> messages.send(1,4,"\u00a0\u200b"));
    }
    @Test void conflict() {
        counts(1);
        rejects(() -> meetings.save(meeting(30,"https://zoom.us")));
    }
    @Test void meetingAccess() {
        rejects(() -> meetings.list(2));
        student();
        rejects(() -> meetings.list(2));
        rejects(() -> meetings.save(meeting(30,"https://zoom.us")));
        rejects(() -> meetings.update(1,5,"cancel",null));
    }

    @Test void send() {
        messages.send(1,4," Merhaba ");
        verify(db).update(contains("INSERT dbo.Mesajlar"),eq(3),eq(4),eq("Merhaba"));
    }
    @Test void blank() { rejects(() -> messages.send(1,4,"  ")); }
    @Test void recipient() {
        rejects(() -> messages.send(1,3,"x"));
        rejects(() -> messages.send(1,9,"x"));
    }
    @Test void privateHistory() { rejects(() -> messages.history(2)); }
    @Test void readOwnInbox() {
        student();
        messages.read(1,10);
        verify(db).update(contains("AliciID=? AND GonderenID=? AND MesajID<=?"),eq(4),eq(3),eq(10));
    }

    PlanService.Form plan(Integer id,int days) {
        return new PlanService.Form(1,id,"Hafta",day,day.plusDays(days-1),null);
    }
    @Test void validWeek() {
        plans.save(plan(null,7));
        verify(db).update(contains("INSERT dbo.CalismaProgramlari"),any(Object[].class));
    }
    @Test void invalidWeek() { rejects(() -> plans.save(plan(null,8))); }
    @Test void overlappingWeek() {
        counts(1);
        rejects(() -> plans.save(plan(null,7)));
    }
    @Test void strandedTask() {
        when(db.queryForObject(contains("FROM dbo.Gorevler"),eq(Integer.class),any(Object[].class))).thenReturn(1);
        rejects(() -> plans.save(plan(8,7)));
    }

    TaskService.Form task(int questions,int minutes) {
        return new TaskService.Form(1,null,8,6,5,"Test",day,questions,minutes);
    }
    @Test void validTask() {
        counts(1);
        tasks.save(task(0,10));
        verify(db).update(contains("INSERT dbo.Gorevler"),any(Object[].class));
    }
    @Test void outsideWeek() { rejects(() -> tasks.save(task(10,20))); }
    @Test void wrongTopic() {
        counts(1);
        when(catalog.matches(5,6)).thenReturn(false);
        rejects(() -> tasks.save(task(10,20)));
    }
    @Test void invalidTargets() {
        counts(1);
        rejects(() -> tasks.save(task(-1,20)));
        rejects(() -> tasks.save(task(0,-1)));
    }
    @Test void foreignTask() {
        student();
        rejects(() -> tasks.save(task(1,1)));
        rejects(() -> tasks.delete(1,9));
        rejects(() -> tasks.complete(1,9,true));
        rejects(() -> tasks.complete(2,9,true));
    }
    @Test void atomicCompletion() {
        student();
        when(db.update(anyString(),any(Object[].class))).thenReturn(1);
        tasks.complete(1,9,true);
        verify(db).update(contains("THEN SYSDATETIME() ELSE NULL END"),eq(true),eq(true),eq(1),eq(9),eq(true));
    }
}
