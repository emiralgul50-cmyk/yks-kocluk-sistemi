package com.ykskocluk.catalog;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.util.Arrays;

import static com.ykskocluk.studyplan.StudentAccess.check;

@Controller
@RequestMapping("/katalog")
public class CatalogController {
    private final CatalogService catalog;

    public CatalogController(CatalogService catalog) {
        this.catalog = catalog;
    }

    @GetMapping
    String index(@RequestParam(required = false) Integer course, Model model) {
        catalog.requireCoach();
        var courses = catalog.courses();
        model.addAttribute("courses", courses);
        model.addAttribute("available", Arrays.stream(Subject.values()).filter(subject -> courses.stream()
                .noneMatch(c -> subject.type().equals(c.type()) && subject.label().equals(c.name()))).toList());
        if (course != null) {
            var selected = courses.stream().filter(c -> c.id() == course).findFirst().orElse(null);
            check(selected != null, "Ders bulunamadı.");
            model.addAttribute("selected", selected);
            model.addAttribute("topics", catalog.topics().stream().filter(topic -> topic.course() == course).toList());
        }
        return "catalog/index";
    }

    @PostMapping("/standart")
    String defaults(RedirectAttributes redirect) {
        catalog.addDefaults();
        return back(null, "Eksik standart dersler eklendi.", redirect);
    }

    @PostMapping("/ders")
    String add(@RequestParam Subject subject, @RequestParam int questions, RedirectAttributes redirect) {
        catalog.addCourse(subject, questions);
        return back(null, "Ders eklendi.", redirect);
    }

    @PostMapping("/ders/guncelle")
    String update(@RequestParam int course, @RequestParam int questions, RedirectAttributes redirect) {
        catalog.updateCourse(course, questions);
        return back(course, "Soru sayısı güncellendi.", redirect);
    }

    @PostMapping("/ders/sil")
    String delete(@RequestParam int course, RedirectAttributes redirect) {
        catalog.deleteCourse(course);
        return back(null, "Ders silindi.", redirect);
    }

    @PostMapping("/konu")
    String saveTopic(@RequestParam int course, @RequestParam(required = false) Integer id,
                     @RequestParam String name, RedirectAttributes redirect) {
        catalog.saveTopic(course, id, name);
        return back(course, "Konu kaydedildi.", redirect);
    }

    @PostMapping("/konu/sil")
    String deleteTopic(@RequestParam int course, @RequestParam int id, RedirectAttributes redirect) {
        catalog.deleteTopic(course, id);
        return back(course, "Konu silindi.", redirect);
    }

    private static String back(Integer course, String message, RedirectAttributes redirect) {
        if (course != null) redirect.addAttribute("course", course);
        redirect.addFlashAttribute("message", message);
        return "redirect:/katalog";
    }
}
