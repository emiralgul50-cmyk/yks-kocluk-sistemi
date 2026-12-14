package com.ykskocluk.exam;

import com.ykskocluk.analysis.ExamTrends;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/denemeler")
public class ExamController {
    private final ExamService exams;

    public ExamController(ExamService exams) {
        this.exams = exams;
    }

    @GetMapping
    String index(@RequestParam(defaultValue = "TYT") ExamType type, Model model) {
        model.addAttribute("type", type);
        Integer student = (Integer) model.getAttribute("sid");
        if (student != null) {
            var history = exams.history(student, type);
            model.addAttribute("history", history.reversed());
            model.addAttribute("chartData", ExamTrends.chart(history));
        }
        return "exam/index";
    }

    @GetMapping("/form")
    String editor(@RequestParam int student, @RequestParam(required = false) Integer id,
                  @RequestParam(required = false) ExamType type, Model model) {
        model.addAttribute("editor", exams.editor(student, id, type));
        model.addAttribute("examId", id);
        return "exam/form";
    }

    @PostMapping("/kaydet")
    String save(@RequestParam int student, @RequestParam(required = false) Integer id,
                @ModelAttribute ExamService.Form form, RedirectAttributes redirect) {
        exams.save(student, id, form);
        redirect.addFlashAttribute("message", "Deneme kaydedildi.");
        return back(student, form.type(), redirect);
    }

    @PostMapping("/sil")
    String delete(@RequestParam int student, @RequestParam int id, RedirectAttributes redirect) {
        var type = exams.delete(student, id);
        redirect.addFlashAttribute("message", "Deneme silindi.");
        return back(student, type, redirect);
    }

    private static String back(int student, ExamType type, RedirectAttributes redirect) {
        redirect.addAttribute("student", student);
        redirect.addAttribute("type", type.name());
        return "redirect:/denemeler";
    }
}
