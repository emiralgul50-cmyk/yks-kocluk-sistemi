package com.ykskocluk.studyplan;

import java.time.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import com.ykskocluk.task.TaskService;

@Controller
@RequestMapping("/study-plans")
public class PlanController {
    private final PlanService service;
    private final TaskService tasks;

    public PlanController(PlanService service, TaskService tasks) {
        this.service = service;
        this.tasks = tasks;
    }

    @GetMapping
    String index(Model model, jakarta.servlet.http.HttpSession session, @RequestParam(required=false) Integer plan) {
        Integer student = (Integer) model.getAttribute("sid");
        if (student==null) return "studyplan/empty";
        var plans = service.list(student);
        model.addAttribute("plans",plans);
        if (plans.isEmpty() && plan==null) return "studyplan/index";
        var today = LocalDate.now(ZoneId.of("Europe/Istanbul"));
        var selected = plans.stream().filter(p -> plan==null ? !p.end().isBefore(today) : p.id()==plan)
                .findFirst().orElseGet(() -> {
                    if (plan!=null) throw StudentAccess.denied();
                    return plans.getLast();
                });
        int index = plans.indexOf(selected);
        if (index>0) model.addAttribute("prev",plans.get(index-1).id());
        if (index+1<plans.size()) model.addAttribute("next",plans.get(index+1).id());
        var rows = tasks.list(student).stream().filter(t -> t.plan()==selected.id()).toList();
        long done = rows.stream().filter(TaskService.Task::done).count();
        var token=java.util.UUID.randomUUID();
        session.setAttribute("weekToken",token);
        model.addAttribute("weekToken",token);
        model.addAttribute("questions",rows.stream().mapToLong(TaskService.Task::questions).sum());
        model.addAttribute("minutes",rows.stream().mapToLong(TaskService.Task::minutes).sum());
        model.addAttribute("late",rows.stream().filter(x->!x.done() && x.day().isBefore(today)).count());
        model.addAttribute("today",today);
        model.addAttribute("week",selected);
        model.addAttribute("rows",rows);
        model.addAttribute("done",done);
        model.addAttribute("percent",rows.isEmpty()?0:Math.round(100.0*done/rows.size()));
        return "studyplan/index";
    }

    @PostMapping
    String save(@ModelAttribute PlanService.Form form) {
        service.save(form);
        return "redirect:/study-plans?student="+form.student() + (form.id()==null ? "" : "&plan="+form.id());
    }
}
