package com.ykskocluk.studyplan;

import com.ykskocluk.exam.ExamResult;
import com.ykskocluk.meeting.MeetingService.Meeting;
import com.ykskocluk.notice.NoticeService;
import com.ykskocluk.task.TaskService;
import com.ykskocluk.task.TaskService.Task;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static com.ykskocluk.studyplan.WeekActions.targets;

class WeekFinalTest {
    final LocalDate day=LocalDate.of(2026,12,14);
    final PlanService.Plan plan=new PlanService.Plan(1,"Plan",day,day.plusDays(6),"");
    final Task task=new Task(2,1,3,4,"Test",day,40,60,true,"Ders","Konu");
    final StudentAccess access=mock(StudentAccess.class);
    final NoticeService notices=mock(NoticeService.class);
    final JdbcTemplate db=mock(JdbcTemplate.class);
    final PlanService plans=mock(PlanService.class);
    final TaskService tasks=mock(TaskService.class);
    final WeekActions service=new WeekActions(access,plans,tasks,db,notices);

    @Test void autoBlank(){
        var r=new ExamResult(1,12,3,null).calculate(20);
        assertEquals(5,r.blank()); assertEquals("11.25",r.net().toPlainString());
    }
    @Test void invalidCounts(){
        assertThrows(ResponseStatusException.class,()->new ExamResult(1,20,1,null).calculate(20));
        assertThrows(ResponseStatusException.class,()->new ExamResult(1,10,1,2).calculate(20));
    }
    @Test void spread(){
        assertEquals(6,targets(plan,task,"daily",List.of()).size());
        assertEquals(4,targets(plan,task,"weekday",List.of()).size());
        assertEquals(1,targets(plan,task,"spread",List.of(day,day)).size());
    }
    @Test void invalidDates(){
        for(String mode:List.of("move","copy","spread"))
            assertThrows(ResponseStatusException.class,()->targets(plan,task,mode,List.of(day.plusWeeks(1))));
    }
    @Test void studentDenied(){
        when(access.get(1)).thenReturn(new StudentAccess.Pair(1,2,3,4,"Test",false));
        for(String mode:List.of("copy","move","week","spread"))
            assertThrows(ResponseStatusException.class,()->service.apply(1,1,2,mode,List.of(day),null,null,null));
        verifyNoInteractions(db,notices);
    }
    void coach(){
        when(access.get(1)).thenReturn(new StudentAccess.Pair(1,2,3,4,"Test",true));
        when(db.queryForObject(anyString(),eq(Integer.class),any(Object[].class))).thenReturn(1);
        when(plans.list(1)).thenReturn(List.of(plan));
    }
    @Test void copyAndUndo(){
        coach();
        var copy=new Task(1,1,3,4,"Test",day.plusDays(1),40,60,false,"Ders","Konu");
        when(tasks.list(1)).thenReturn(List.of(task),List.of(task,copy));
        var undo=service.apply(1,1,2,"copy",List.of(copy.day()),null,null,null);
        assertEquals(List.of(copy),undo.after());
        verify(notices).send(eq(4),anyString(),anyString(),anyString(),anyString());
        service.undo(undo);
        verify(tasks).delete(1,1);
        verify(tasks,never()).delete(1,2);
    }
    @Test void changedTaskBlocksUndo(){
        coach();
        when(tasks.list(1)).thenReturn(List.of());
        assertThrows(ResponseStatusException.class,()->service.undo(new WeekActions.Undo(1,3,plan,List.of(task),null,false)));
        verify(tasks,never()).delete(anyInt(),anyInt());
    }
    @Test void moveKeepsIdentityAndUndoRestoresDate(){
        coach();
        var moved=new Task(2,1,3,4,"Test",day.plusDays(2),40,60,true,"Ders","Konu");
        when(tasks.list(1)).thenReturn(List.of(task),List.of(moved));
        when(db.update(anyString(),any(Object[].class))).thenReturn(1);
        var undo=service.apply(1,1,2,"move",List.of(moved.day()),null,null,null);
        assertEquals(task,undo.original());
        service.undo(undo);
        verify(db).update(startsWith("UPDATE dbo.Gorevler"),eq(day),eq(1),eq(2));
        verifyNoInteractions(notices);
    }

    @Test void expiredDoesNotComplete(){
        var m=new Meeting(1,"Sesli",day.atTime(10,0),day.atTime(11,0),null,"Planlandi",null);
        assertEquals("Süresi Geçti",m.display(day.atTime(12,0)));
        assertEquals("Planlandi",m.status());
    }
}
