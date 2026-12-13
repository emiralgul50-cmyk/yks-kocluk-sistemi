package com.ykskocluk.dashboard;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

@Controller
public class PanelController {
    private final PanelAccount.Lookup accounts;
    private final PanelData data;
    PanelController(PanelAccount.Lookup accounts, PanelData data) {
        this.accounts = accounts;
        this.data = data;
    }

    @GetMapping("/login")
    String login(Authentication auth) {
        return auth == null ? "auth/login" : "redirect:/";
    }

    @GetMapping({"/", "/dashboard"})
    String dashboard(Authentication auth, Model model,
                     @RequestParam(defaultValue = "0") int hafta,
                     @RequestParam(defaultValue = "TYT") String tur) {
        var account = accounts.current(auth);
        int offset = Math.clamp(hafta, -520, 520);
        var start = LocalDate.now().with(DayOfWeek.MONDAY).plusWeeks(offset);
        var format = DateTimeFormatter.ofPattern("d MMM", Locale.forLanguageTag("tr"));
        String type = "AYT".equals(tur) ? "AYT" : "TYT";
        model.addAttribute("me", account);
        model.addAttribute("page", "Ana Panel");
        model.addAttribute("week", offset);
        model.addAttribute("dates", start.format(format)+" – "+start.plusDays(6).format(format)+" "+start.plusDays(6).getYear());
        model.addAttribute("type", type);
        data.load(account, start, type, model);
        return "dashboard/index";
    }
}
