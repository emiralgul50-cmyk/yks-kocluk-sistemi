package com.ykskocluk.user;

import com.ykskocluk.dashboard.PanelAccount;
import com.ykskocluk.student.repository.OgrenciRepository;
import com.ykskocluk.user.entity.Kullanici;
import com.ykskocluk.user.repository.KocRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class ProfileController {
    private final PanelAccount.Lookup accounts;
    private final KocRepository coaches;
    private final OgrenciRepository students;

    public ProfileController(PanelAccount.Lookup accounts, KocRepository coaches, OgrenciRepository students) {
        this.accounts = accounts;
        this.coaches = coaches;
        this.students = students;
    }

    @GetMapping("/profil")
    @Transactional(readOnly = true)
    public String profile(Authentication auth, Model model) {
        var me = accounts.current(auth);
        model.addAttribute("page", "Profilim");
        model.addAttribute("me", me);
        Kullanici user;
        if (me.coach()) {
            var coach = coaches.findById(me.profileId()).orElseThrow(ProfileController::missing);
            user = coach.getKullanici();
            model.addAttribute("specialty", coach.getUzmanlikAlani());
            model.addAttribute("years", coach.getDeneyimYili());
            model.addAttribute("total", students.countByKoc_KocId(me.profileId()));
        } else {
            var student = students.findById(me.profileId()).orElseThrow(ProfileController::missing);
            user = student.getKullanici();
            var coach = student.getKoc().getKullanici();
            model.addAttribute("mentor", coach.getAd() + " " + coach.getSoyad());
            model.addAttribute("school", student.getOkul().getOkulAdi());
            model.addAttribute("grade", student.getSinif());
            model.addAttribute("track", student.getPuanTuru());
            model.addAttribute("university", student.getHedefUniversite());
            model.addAttribute("department", student.getHedefBolum());
            model.addAttribute("rank", student.getHedefSiralama());
        }
        model.addAttribute("email", user.getEmail());
        model.addAttribute("phone", user.getTelefon());
        model.addAttribute("joined", user.getKayitTarihi().toLocalDate());
        return "profile/index";
    }

    private static AccessDeniedException missing() {
        return new AccessDeniedException("Profil bulunamadı.");
    }
}
