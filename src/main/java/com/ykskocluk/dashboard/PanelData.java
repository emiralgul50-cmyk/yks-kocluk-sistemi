package com.ykskocluk.dashboard;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.ui.Model;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
class PanelData {
    private final JdbcTemplate db;
    PanelData(JdbcTemplate db) { this.db = db; }

    // Her sorgu kapsamını oturumdaki profil belirler.
    void load(PanelAccount account, LocalDate monday, String type, Model model) {
        String scope = account.coach() ? "o.KocID=?" : "o.OgrenciID=?";
        int id = account.profileId();
        LocalDate next = monday.plusWeeks(1);
        var students = db.queryForList("""
                SELECT o.OgrenciID, u.Ad+' '+u.Soyad AS Ad, o.HedefUniversite, o.HedefBolum,
                       o.PuanTuru, o.HedefSiralama, k.Ad+' '+k.Soyad AS Koc
                FROM dbo.Ogrenciler o JOIN dbo.Kullanicilar u ON u.KullaniciID=o.KullaniciID
                JOIN dbo.Koclar c ON c.KocID=o.KocID JOIN dbo.Kullanicilar k ON k.KullaniciID=c.KullaniciID
                WHERE """ + " " + scope + " ORDER BY u.Ad,u.Soyad", id);
        model.addAttribute("students", students);

        String meetings = account.coach() ? "g.KocID=?" : "g.OgrenciID=?";
        model.addAttribute("meetingCount", db.queryForObject("""
                SELECT COUNT(*) FROM dbo.Gorusmeler g
                WHERE g.Durum <> 'Iptal' AND g.BaslangicZamani>=? AND g.BaslangicZamani<?
                AND """ + " " + meetings, Integer.class, monday, next, id));
        model.addAttribute("meetings", db.queryForList("""
                SELECT TOP (4) u.Ad+' '+u.Soyad AS Ogrenci, k.Ad+' '+k.Soyad AS Koc,
                  g.GorusmeTuru, FORMAT(g.BaslangicZamani,'dd MMM · HH:mm','tr-TR') AS Zaman
                FROM dbo.Gorusmeler g
                JOIN dbo.Ogrenciler o ON o.OgrenciID=g.OgrenciID
                JOIN dbo.Kullanicilar u ON u.KullaniciID=o.KullaniciID
                JOIN dbo.Koclar c ON c.KocID=g.KocID
                JOIN dbo.Kullanicilar k ON k.KullaniciID=c.KullaniciID
                WHERE g.Durum='Planlandi' AND g.BaslangicZamani>=? AND
                """ + meetings + " ORDER BY g.BaslangicZamani", LocalDateTime.now(), id));

        var tasks = db.queryForList("""
                SELECT g.GorevAdi, CAST(g.TamamlandiMi AS int) AS Bitti, d.DersAdi,
                       FORMAT(g.GorevTarihi,'dd MMM','tr-TR') AS Gun,
                       u.Ad+' '+u.Soyad AS Ad, t.KonuAdi
                FROM dbo.Gorevler g
                JOIN dbo.CalismaProgramlari p ON g.ProgramID=p.ProgramID
                JOIN dbo.Ogrenciler o ON o.OgrenciID=p.OgrenciID
                JOIN dbo.Kullanicilar u ON u.KullaniciID=o.KullaniciID
                JOIN dbo.Konular t ON t.KonuID=g.KonuID JOIN dbo.Dersler d ON d.DersID=t.DersID
                WHERE g.GorevTarihi>=? AND g.GorevTarihi<? AND
                """ + scope + " ORDER BY g.GorevTarihi,g.GorevID", monday, next, id);
        model.addAttribute("tasks", tasks);
        model.addAttribute("completed", tasks.stream().filter(t -> t.get("Bitti").equals(1)).count());
        var progress = tasks.stream().collect(Collectors.groupingBy(t -> t.get("DersAdi").toString(),
                LinkedHashMap::new, Collectors.averagingInt(t -> (int)t.get("Bitti") * 100)));
        model.addAttribute("progress", progress);

        // Son iki aynı tür deneme arasındaki farkı öğrenci bazında hesapla.
        var scores = db.queryForList("""
                SELECT d.OgrenciID, u.Ad+' '+u.Soyad AS Ad, d.DenemeAdi,
                       FORMAT(d.SinavTarihi,'dd MMM yy','tr-TR') AS Gun,
                       CAST(SUM(s.DogruSayisi-s.YanlisSayisi/4.0) AS decimal(15,2)) AS Net
                FROM dbo.Denemeler d JOIN dbo.Ogrenciler o ON d.OgrenciID=o.OgrenciID
                JOIN dbo.Kullanicilar u ON u.KullaniciID=o.KullaniciID
                JOIN dbo.DenemeSonuclari s ON s.DenemeID=d.DenemeID
                WHERE d.DenemeTuru=? AND %s
                GROUP BY d.DenemeID,d.OgrenciID,d.DenemeAdi,d.SinavTarihi,u.Ad,u.Soyad
                ORDER BY d.SinavTarihi,d.DenemeID
                """.formatted(scope), type, id);
        model.addAttribute("scores", scores);
        var series = scores.stream().collect(Collectors.groupingBy(s -> s.get("OgrenciID")));
        var mean = series.values().stream().filter(list -> list.size() >= 2)
                .mapToDouble(list -> ((Number)list.getLast().get("Net")).doubleValue()
                        - ((Number)list.get(list.size()-2).get("Net")).doubleValue()).average();
        model.addAttribute("delta", mean.isPresent()
                ? String.format(Locale.forLanguageTag("tr"), "%+.2f", mean.getAsDouble()) : "—");
    }
}
