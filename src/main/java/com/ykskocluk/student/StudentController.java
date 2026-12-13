package com.ykskocluk.student;

import com.ykskocluk.dashboard.PanelAccount;
import com.ykskocluk.student.repository.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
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
    private final PanelAccount.Lookup accounts;
    private final OgrenciRepository students;
    private final OkulRepository schools;

    StudentController(PanelAccount.Lookup accounts, OgrenciRepository students, OkulRepository schools) {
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
