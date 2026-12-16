package com.ykskocluk.studyplan;

import com.ykskocluk.dashboard.PanelAccount;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.dao.DataAccessException;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import jakarta.servlet.http.HttpServletResponse;

@ControllerAdvice(basePackages = {"com.ykskocluk.meeting","com.ykskocluk.message",
        "com.ykskocluk.studyplan","com.ykskocluk.task","com.ykskocluk.exam","com.ykskocluk.catalog"})
public class ModuleAdvice {
    private final StudentAccess access;

    private final PanelAccount.Lookup accounts;

    public ModuleAdvice(StudentAccess access, PanelAccount.Lookup accounts) {
        this.accounts = accounts;
        this.access = access;
    }

    @ModelAttribute
    void prepare(@RequestParam(required=false) Integer student, Model model,
                 Authentication authentication, HttpServletRequest request) {
        model.addAttribute("me", accounts.current(authentication));
        String path = request.getRequestURI().substring(request.getContextPath().length());
        model.addAttribute("page", switch (path.split("/")[1]) {
            case "meetings" -> "Görüşmeler";
            case "messages" -> "Mesajlaşma";
            case "study-plans" -> "Çalışma Programı";
            case "tasks" -> "Görev Takibi";
            case "denemeler" -> "Denemeler";
            case "katalog" -> "Ders ve Konu Kataloğu";
            default -> "Panel";
        });
        var choices = access.choices();
        model.addAttribute("choices", choices);
        if (student != null || !choices.isEmpty()) {
            var pair = student == null ? choices.getFirst() : choices.stream()
                    .filter(p -> p.student() == student).findFirst().orElseThrow(StudentAccess::denied);
            model.addAttribute("pair", pair);
            model.addAttribute("sid", pair.student());
        }
    }

    @ExceptionHandler({org.springframework.validation.BindException.class,
            org.springframework.beans.TypeMismatchException.class,
            org.springframework.web.bind.ServletRequestBindingException.class})
    String invalid(Model model, HttpServletResponse response) {
        response.setStatus(400);
        model.addAttribute("detail", "Zorunlu alanları, tarihleri ve sayısal değerleri kontrol edin.");
        return "studyplan/error";
    }

    @ExceptionHandler({ResponseStatusException.class, DataAccessException.class})
    String error(Exception ex, Model model, HttpServletResponse response) {
        int status = ex instanceof ResponseStatusException e ? e.getStatusCode().value() : 409;
        response.setStatus(status);
        String message = status == 403 ? "Bu işlem için güncel bir koç ve öğrenci eşleşmesi gerekiyor."
                : "İşlem kaydedilemedi. Sayfayı yenileyip tekrar deneyin.";
        if (ex instanceof ResponseStatusException e && e.getReason() != null) message = e.getReason();
        model.addAttribute("detail", message);
        return "studyplan/error";
    }
}
