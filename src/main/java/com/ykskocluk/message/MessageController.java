package com.ykskocluk.message;

import java.time.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/messages")
public class MessageController {
    private final MessageService service;

    public MessageController(MessageService service) {
        this.service = service;
    }

    @GetMapping
    String index(Model model) {
        Integer student = (Integer) model.getAttribute("sid");
        if (student==null) return "studyplan/empty";
        var rows = service.history(student);
        model.addAttribute("rows",rows);
        model.addAttribute("counts",service.unread(student));
        model.addAttribute("last",rows.stream().mapToInt(MessageService.Message::id).max().orElse(0));
        return "message/index";
    }

    @PostMapping
    String send(@RequestParam int student, @RequestParam int recipient, @RequestParam String body) {
        service.send(student,recipient,body);
        return "redirect:/messages?student="+student;
    }

    @PostMapping("/read")
    String read(@RequestParam int student, @RequestParam int last) {
        service.read(student,last);
        return "redirect:/messages?student="+student;
    }
}
