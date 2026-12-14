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
        var ordered=java.util.List.of(Subject.TURKCE,Subject.SOSYAL,Subject.TEMEL_MATEMATIK,Subject.FEN);
        var courses = catalog.courses().stream().sorted(java.util.Comparator.comparingInt(c ->
                Arrays.stream(Subject.values()).filter(s->s.type().equals(c.type()) && s.label().equals(c.name()))
                    .mapToInt(s->ordered.contains(s)?ordered.indexOf(s):s.ordinal()).findFirst().orElse(99))).toList();
        model.addAttribute("courses", courses);
        var names=new java.util.HashMap<Integer,java.util.List<String>>();
        var fields=new java.util.HashMap<Integer,String>();
        var topics=catalog.topics();
        for(var c:courses) {
            names.put(c.id(),topics.stream().filter(x->x.course()==c.id()).map(x->x.name()).toList());
            fields.put(c.id(),String.join(" ",java.util.List.of("SAY","EA","SOZ").stream()
                    .filter(s->Subject.allows(c.type(),c.name(),s)).toList()));
        }
        model.addAttribute("names",names);
        model.addAttribute("tracks",fields);
        model.addAttribute("available", Arrays.stream(Subject.values()).filter(subject -> courses.stream()
                .noneMatch(c -> subject.type().equals(c.type()) && subject.label().equals(c.name()))).toList());
        if (course != null) {
            var selected = courses.stream().filter(c -> c.id() == course).findFirst().orElse(null);
            check(selected != null, "Ders bulunamadı.");
            model.addAttribute("selected", selected);
            model.addAttribute("topics", topics.stream().filter(topic -> topic.course() == course).toList());
        }
        return "catalog/index";
    }

    @PostMapping("/konular")
    String topics(RedirectAttributes redirect) {
        int count=catalog.addTopics();
        return back(null,count==0?"Standart konular zaten güncel.":count+" yeni konu başarıyla eklendi.",redirect);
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
