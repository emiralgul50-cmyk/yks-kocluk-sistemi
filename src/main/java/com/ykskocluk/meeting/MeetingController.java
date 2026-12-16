package com.ykskocluk.meeting;

import java.time.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/meetings")
public class MeetingController {
    private final MeetingService service;

    public MeetingController(MeetingService service) {
        this.service = service;
    }

    @GetMapping
    String index(Model model) {
        Integer student = (Integer) model.getAttribute("sid");
        if (student==null) return "studyplan/empty";
        var rows = service.list(student);
        var owners=new java.util.HashMap<Integer,Integer>();
        var names=new java.util.HashMap<Integer,String>();
        var calendar=new java.util.ArrayList<MeetingService.Meeting>();
        if(model.getAttribute("choices") instanceof java.util.List<?> choices) {
            for(Object item:choices) {
                var pair=(com.ykskocluk.studyplan.StudentAccess.Pair)item;
                if(!pair.coach()) break;
                for(var m:pair.student()==student?rows:service.list(pair.student())) {
                    names.put(m.id(),pair.name());
                    owners.put(m.id(),pair.student());
                    calendar.add(m);
                }
            }
        }
        model.addAttribute("calendarRows",calendar);
        model.addAttribute("studentNames",names);
        model.addAttribute("owners",owners);
        var now = LocalDateTime.now(ZoneId.of("Europe/Istanbul"));
        var monday = now.toLocalDate().with(DayOfWeek.MONDAY);
        model.addAttribute("rows",rows);
        model.addAttribute("now",now);
        model.addAttribute("upcoming", rows.stream()
                .filter(m -> m.status().equals("Planlandi") && m.start().isAfter(now))
                .limit(3).toList());
        model.addAttribute("monday",monday);
        model.addAttribute("goals",rows.stream().filter(m -> m.status().equals("Tamamlandi")
                && !m.start().toLocalDate().isBefore(monday) && m.start().toLocalDate().isBefore(monday.plusWeeks(1)))
                .map(MeetingService.Meeting::type).toList());
        return "meeting/index";
    }

    @PostMapping("/update")
    String update(@RequestParam int student, @RequestParam int id, @RequestParam String action,
                  @RequestParam(required=false) String note) {
        service.update(student,id,action,note);
        return "redirect:/meetings?student="+student;
    }

    @PostMapping
    String save(@ModelAttribute MeetingService.Form form) {
        service.save(form);
        return "redirect:/meetings?student="+form.student();
    }
}
