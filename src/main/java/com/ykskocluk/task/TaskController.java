package com.ykskocluk.task;

import java.time.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import com.ykskocluk.studyplan.PlanService;

@Controller
@RequestMapping("/tasks")
public class TaskController {
    private final TaskService service;
    private final PlanService plans;
    private final Catalog catalog;

    public TaskController(TaskService service, PlanService plans, Catalog catalog) {
        this.service = service;
        this.plans = plans;
        this.catalog = catalog;
    }

    @GetMapping
    String index(Model model) {
        Integer student = (Integer) model.getAttribute("sid");
        if (student==null) return "studyplan/empty";
        model.addAttribute("plans",plans.list(student));
        model.addAttribute("rows",service.list(student));
        var today=LocalDate.now(ZoneId.of("Europe/Istanbul"));
        model.addAttribute("today",today);
        model.addAttribute("monday",today.with(DayOfWeek.MONDAY));
        model.addAttribute("sunday",today.with(DayOfWeek.SUNDAY));
        var topics = catalog.topics();
        var courses = new java.util.LinkedHashMap<Integer,String>();
        topics.forEach(t -> courses.put(t.course(),t.subject()));
        model.addAttribute("courses",courses);
        model.addAttribute("topics",topics);
        return "task/index";
    }

    @PostMapping("/selected")
    String selected(@RequestParam int student,@RequestParam java.util.List<Integer> ids) {
        service.removeSelected(student,ids);
        return "redirect:/tasks?student="+student;
    }

    @PostMapping("/delete")
    String delete(@RequestParam int student, @RequestParam int id) {
        service.delete(student,id);
        return "redirect:/tasks?student="+student;
    }

    @PostMapping("/complete")
    String complete(@RequestParam int student, @RequestParam int id, @RequestParam boolean done) {
        service.complete(student,id,done);
        return "redirect:/tasks?student="+student;
    }

    @PostMapping
    String save(@ModelAttribute TaskService.Form form) {
        service.save(form);
        return "redirect:/tasks?student="+form.student();
    }
}
