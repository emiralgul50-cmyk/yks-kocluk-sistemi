package com.ykskocluk.studyplan;

import jakarta.servlet.http.HttpSession;
import java.time.LocalDate;
import java.util.*;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import static com.ykskocluk.studyplan.StudentAccess.*;

@Controller
@RequestMapping("/study-plans/actions")
public class WeekController {
    private final WeekActions actions;
    public WeekController(WeekActions actions) { this.actions=actions; }

    @PostMapping
    String submit(HttpSession session, RedirectAttributes flash,@RequestParam UUID token,
                  @RequestParam int student,@RequestParam int plan,@RequestParam(required=false) Integer id,
                  @RequestParam String mode,@RequestParam(required=false) List<LocalDate> days,
                  @RequestParam(required=false) String title,@RequestParam(required=false) LocalDate start,
                  @RequestParam(required=false) LocalDate end) {
        synchronized(org.springframework.web.util.WebUtils.getSessionMutex(session)) {
            check(token.equals(session.getAttribute("weekToken")),"Sayfayı yenileyin. Bu işlem daha önce gönderilmiş olabilir.");
            session.removeAttribute("weekToken");
            var result=actions.apply(student,plan,id,mode,days==null?List.of():days,title,start,end);
            session.setAttribute("undoWeek",result);
            session.setAttribute("undoKey",token);
            flash.addFlashAttribute("undoKey",token);
            return "redirect:/study-plans?student="+student+"&plan="+result.plan().id();
        }
    }

    @PostMapping("/undo")
    String undo(HttpSession session,@RequestParam UUID key) {
        synchronized(org.springframework.web.util.WebUtils.getSessionMutex(session)) {
            check(key.equals(session.getAttribute("undoKey")),"Bu işlem artık geri alınamaz.");
            var result=(WeekActions.Undo)session.getAttribute("undoWeek");
            actions.undo(result);
            session.removeAttribute("undoWeek");
            session.removeAttribute("undoKey");
            return "redirect:/study-plans?student="+result.student()+(result.copiedWeek()?"":"&plan="+result.plan().id());
        }
    }
}
