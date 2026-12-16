package com.ykskocluk.student;

import com.ykskocluk.dashboard.PanelAccount;
import com.ykskocluk.student.repository.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.dao.DataIntegrityViolationException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/ogrenciler")
public class StudentController {
    @org.springframework.beans.factory.annotation.Autowired private com.ykskocluk.exam.ExamService exams;
    @org.springframework.beans.factory.annotation.Autowired private com.ykskocluk.task.TaskService tasks;
    @org.springframework.beans.factory.annotation.Autowired private com.ykskocluk.meeting.MeetingService meetings;
    private final PanelAccount.Lookup accounts;
    private final OgrenciRepository students;
    private final OkulRepository schools;
    private final StudentRegistration registration;

    StudentController(PanelAccount.Lookup accounts, OgrenciRepository students, OkulRepository schools,
                      StudentRegistration registration) {
        this.registration = registration;
        this.accounts = accounts;
        this.students = students;
        this.schools = schools;
    }

    @ModelAttribute("me")
    PanelAccount coach(Authentication auth, Model model) {
        var coach = accounts.current(auth);
        if (!coach.coach()) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        model.addAttribute("page", "Öğrenciler");
        return coach;
    }

    @GetMapping
    String list(@ModelAttribute(value="me", binding=false) PanelAccount coach, Model model) {
        model.addAttribute("students", students.findByKoc_KocId(coach.profileId()));
        return "student/list";
    }

    @GetMapping("/yeni")
    String newStudent(@ModelAttribute("form") StudentRegistration.Form form, Model model) {
        model.addAttribute("schools", schools.findAll());
        model.addAttribute("latestBirth", LocalDate.now().minusDays(1));
        return "student/new";
    }

    @PostMapping("/yeni")
    String register(@ModelAttribute(value="me", binding=false) PanelAccount coach,
                    @Valid @ModelAttribute("form") StudentRegistration.Form form, BindingResult result,
                    @RequestParam(defaultValue="") String password, Model model, RedirectAttributes flash) {
        if (result.hasErrors() || form.birthDate().getYear() < 1) {
            model.addAttribute("problem", "Alanları kontrol edin. Geçerli bir e-posta, geçmiş bir doğum tarihi ve pozitif bir sıralama girin.");
        } else if (password.isBlank() || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            model.addAttribute("problem", "Şifre boş bırakılamaz ve 72 baytı aşamaz.");
        } else {
            try {
                registration.create(coach, form, password);
                flash.addFlashAttribute("created", form.firstName().strip() + " " + form.lastName().strip());
                return "redirect:/ogrenciler";
            } catch (StudentRegistration.InvalidRegistration e) {
                model.addAttribute("problem", e.getMessage());
            } catch (DataIntegrityViolationException e) {
                model.addAttribute("problem", "Kayıt oluşturulamadı. E-posta adresini ve okul seçimini kontrol edin.");
            }
        }
        return newStudent(form, model);
    }

    public record Goals(@NotBlank @Size(max=100) String university,
                        @NotBlank @Size(max=100) String department,
                        @NotNull @Positive Integer rank,
                        @Pattern(regexp="SAY|EA|SOZ") @NotNull String scoreType,
                        @NotNull Integer schoolId) {}

    @GetMapping("/{id}")
    String detail(@PathVariable Integer id, @ModelAttribute(value="me", binding=false) PanelAccount coach, Model model) {
        var student = students.findByOgrenciIdAndKoc_KocId(id, coach.profileId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        model.addAttribute("student", student);
        var stats=new java.util.LinkedHashMap<String,String>();
        var tr=java.util.Locale.forLanguageTag("tr");
        for(var type:com.ykskocluk.exam.ExamType.values()) {
            var values=exams.history(id,type).stream().filter(e->!e.scores().isEmpty()).map(e->e.net()).toList();
            stats.put("Son "+type,values.isEmpty()?"Kayıt yok":String.format(tr,"%.2f",values.getLast()));
            stats.put(type+" farkı",values.size()<2?"İki sonuç gerekli":String.format(tr,"%+.2f",
                    values.getLast().subtract(values.get(values.size()-2))));
        }
        var rows=tasks.list(id);
        var list=meetings.list(id);
        var now=java.time.LocalDateTime.now(java.time.ZoneId.of("Europe/Istanbul"));
        var fmt=java.time.format.DateTimeFormatter.ofPattern("dd MMM HH:mm",tr);
        stats.put("Tüm görevler",rows.isEmpty()?"Görev yok":"%"+Math.round(100.0*rows.stream().filter(x->x.done()).count()/rows.size()));
        stats.put("Yaklaşan görüşme",list.stream().filter(x->x.status().equals("Planlandi")&&x.start().isAfter(now))
                .map(x->x.start().format(fmt)).findFirst().orElse("Yok"));
        stats.put("Son görüşme",list.reversed().stream().filter(x->!x.end().isAfter(now))
                .map(x->x.start().format(fmt)+" · "+x.display(now)).findFirst().orElse("Yok"));
        stats.put("Son eklenen görev",rows.stream().max(java.util.Comparator.comparingInt(x->x.id()))
                .map(x->x.title()+(x.done()?" ✓":" · Bekliyor")).orElse("Yok"));
        model.addAttribute("stats",stats);
        model.addAttribute("progress",rows.isEmpty()?null:Math.round(100.0*rows.stream().filter(x->x.done()).count()/rows.size()));
        model.addAttribute("recentTasks",rows.stream().sorted(java.util.Comparator.comparingInt(
                com.ykskocluk.task.TaskService.Task::id).reversed()).limit(3).toList());
        model.addAttribute("recentMeetings",list.reversed().stream().filter(x->!x.start().isAfter(now))
                .limit(3).map(x->x.start().format(fmt)+" · "+x.label()+" · "+x.display(now)).toList());
        model.addAttribute("schools", schools.findAll());
        if (!model.containsAttribute("goals")) {
            model.addAttribute("goals", new Goals(student.getHedefUniversite(), student.getHedefBolum(),
                    student.getHedefSiralama(), student.getPuanTuru(), student.getOkul().getOkulID()));
        }
        return "student/detail";
    }

    @Transactional
    @PostMapping("/{id}")
    String save(@PathVariable Integer id, @ModelAttribute(value="me", binding=false) PanelAccount coach,
                @Valid @ModelAttribute("goals") Goals goals, BindingResult result,
                Model model, RedirectAttributes flash) {
        var student = students.findByOgrenciIdAndKoc_KocId(id, coach.profileId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (result.hasErrors() || !schools.existsById(goals.schoolId())) {
            model.addAttribute("invalid", true);
            return detail(id, coach, model);
        }
        student.setHedefUniversite(goals.university().strip());
        student.setHedefBolum(goals.department().strip());
        student.setHedefSiralama(goals.rank());
        student.setPuanTuru(goals.scoreType());
        student.setOkul(schools.getReferenceById(goals.schoolId()));
        flash.addFlashAttribute("saved", true);
        return "redirect:/ogrenciler/" + id;
    }
}
