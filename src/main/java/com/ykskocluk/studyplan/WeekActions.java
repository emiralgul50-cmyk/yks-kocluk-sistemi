package com.ykskocluk.studyplan;

import com.ykskocluk.task.TaskService;
import com.ykskocluk.task.TaskService.Task;
import java.time.LocalDate;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static com.ykskocluk.studyplan.StudentAccess.*;

@Service
@Transactional
public class WeekActions {
    public record Undo(int student, int owner, PlanService.Plan plan, List<Task> after,
                       Task original, boolean copiedWeek) {}
    private final StudentAccess access;
    private final PlanService plans;
    private final TaskService tasks;
    private final com.ykskocluk.notice.NoticeService notices;
    private final JdbcTemplate db;

    public WeekActions(StudentAccess access, PlanService plans, TaskService tasks, JdbcTemplate db,
            com.ykskocluk.notice.NoticeService notices) {
        this.notices=notices;
        this.access=access; this.plans=plans; this.tasks=tasks; this.db=db;
    }

    private PlanService.Plan lock(int student,int plan) {
        check(db.queryForObject("""
            SELECT COUNT(*) FROM dbo.CalismaProgramlari WITH(UPDLOCK,HOLDLOCK)
            WHERE ProgramID=? AND OgrenciID=?
            """,Integer.class,plan,student)==1,"Program bulunamadı.");
        db.queryForObject("SELECT COUNT(*) FROM dbo.Gorevler WITH(UPDLOCK,HOLDLOCK) WHERE ProgramID=?",Integer.class,plan);
        return plans.list(student).stream().filter(p->p.id()==plan).findFirst().orElseThrow(StudentAccess::denied);
    }

    static List<LocalDate> targets(PlanService.Plan plan,Task source,String mode,List<LocalDate> days) {
        var result=switch(mode) {
            case "daily","weekday" -> plan.days().stream().filter(d->!d.equals(source.day()))
                    .filter(d->mode.equals("daily") || d.getDayOfWeek().getValue()<=5).toList();
            case "copy","move","spread" -> days.stream().distinct().toList();
            default -> throw denied();
        };
        check(!result.isEmpty() && result.stream().allMatch(plan::includes),"Program içinden gün seçin.");
        check(!Set.of("move","copy").contains(mode) || result.size()==1,"Tek bir gün seçin.");
        return result;
    }

    private int copy(Task task, int dest, LocalDate day) {
        return db.queryForObject("""
            SET NOCOUNT ON;
            DECLARE @ids TABLE(id int);
            INSERT dbo.Gorevler(ProgramID,KonuID,GorevAdi,GorevTarihi,HedefSoruSayisi,HedefSureDakika,TamamlandiMi)
            OUTPUT inserted.GorevID INTO @ids VALUES(?,?,?,?,?,?,0);
            SET NOCOUNT OFF;
            SELECT id FROM @ids
            """,Integer.class,dest,task.topic(),task.title(),day,task.questions(),task.minutes());
    }

    public Undo apply(int student,int plan,Integer id,String mode,List<LocalDate> days,
                      String title,LocalDate start,LocalDate end) {
        var pair=access.get(student);
        pair.requireCoach();
        var week=lock(student,plan);
        var rows=tasks.list(student).stream().filter(x->x.plan()==plan).toList();
        Set<Integer> ids=new HashSet<>();
        Task original=null;
        boolean whole="week".equals(mode);
        if(whole) {
            check(start!=null && start.isAfter(week.end()),"Kaynak haftadan sonraki bir tarih seçin.");
            plans.save(new PlanService.Form(student,null,title,start,end,week.description()));
            var dest=plans.list(student).stream().filter(x->x.start().equals(start)).findFirst().orElseThrow();
            for(var task:rows) ids.add(copy(task,dest.id(),start.with(java.time.temporal.TemporalAdjusters.nextOrSame(task.day().getDayOfWeek()))));
            week=dest;
        } else {
            Task source=rows.stream().filter(x->Objects.equals(x.id(),id)).findFirst().orElseThrow(StudentAccess::denied);
            var dates=targets(week,source,mode,days);
            if("move".equals(mode)) {
                original=source;
                changed(db.update("UPDATE dbo.Gorevler SET GorevTarihi=? WHERE ProgramID=? AND GorevID=?",dates.getFirst(),plan,id));
                ids.add(id);
            } else for(var d:dates) ids.add(copy(source,plan,d));
        }
        var after=tasks.list(student).stream().filter(x->ids.contains(x.id())).toList();
        check(after.size()==ids.size(),"Görevler doğrulanamadı.");
        if(original==null && !ids.isEmpty()) notices.send(pair.peer(),"batch-"+Collections.min(ids),
                "Çalışma programı",week.title()+" · "+week.dayLabel(week.start())+" – "+week.dayLabel(week.end())+" · "+ids.size()+" yeni görev eklendi.","/tasks?student="+student+"&plan="+week.id());
        return new Undo(student,pair.me(),week,after,original,whole);
    }

    public void undo(Undo u) {
        var pair=access.get(u.student());
        pair.requireCoach();
        if(pair.me()!=u.owner()) throw denied();
        int plan=u.plan().id();
        var current=lock(u.student(),plan);
        var rows=tasks.list(u.student()).stream().filter(x->x.plan()==plan).toList();
        check(current.equals(u.plan()) && rows.containsAll(u.after()) && (!u.copiedWeek() || rows.size()==u.after().size()),
                "Kayıt değişmiş. Güncel verileri korumak için geri alma durduruldu.");
        if(u.original()!=null) {
            changed(db.update("UPDATE dbo.Gorevler SET GorevTarihi=? WHERE ProgramID=? AND GorevID=?",
                    u.original().day(),plan,u.original().id()));
        } else {
            if(!u.after().isEmpty()) notices.reverseBatch(pair.peer(),u.student(),plan,
                    u.after().stream().mapToInt(Task::id).min().orElseThrow());
            for(var row:u.after()) tasks.delete(u.student(),row.id());
            if(u.copiedWeek()) changed(db.update("DELETE FROM dbo.CalismaProgramlari WHERE OgrenciID=? AND ProgramID=?",u.student(),plan));
        }
    }
}
