package com.ykskocluk.dashboard;

import com.ykskocluk.student.repository.OgrenciRepository;
import com.ykskocluk.user.repository.KullaniciRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
class PanelTest {
    @Autowired WebApplicationContext context;
    @Autowired OgrenciRepository students;
    @Autowired KullaniciRepository users;
    @Autowired JdbcTemplate db;
    MockMvc mvc;

    @BeforeEach
    void setup() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @Test
    void loginAndPermissions() throws Exception {
        mvc.perform(get("/")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/login")).andExpect(status().isOk()).andExpect(view().name("auth/login"));
        mvc.perform(get("/ogrenciler").with(user("ece@example.invalid").roles("OGRENCI")))
                .andExpect(status().isForbidden());
        mvc.perform(post("/ogrenciler/1").with(user("ada@example.invalid").roles("KOC")))
                .andExpect(status().isForbidden());
    }

    @Test
    void studentPanel() throws Exception {
        var result = mvc.perform(get("/").with(user("ece@example.invalid").roles("OGRENCI")))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertTrue(result.contains("Ece"));
        assertFalse(result.contains("Can Koru"));
    }

    @Test
    @Transactional
    void dashboardAcceptsTheFullSupportedNetRange() throws Exception {
        db.update("""
            SET NOCOUNT ON;
            INSERT dbo.Dersler (SinavTuru,DersAdi,SoruSayisi) VALUES ('AYT',N'Net sınırı testi',1000002);
            DECLARE @course int = SCOPE_IDENTITY();
            INSERT dbo.Denemeler (OgrenciID,DenemeAdi,DenemeTuru,YayinAdi,SinavTarihi)
            SELECT o.OgrenciID,N'Net sınırı testi','AYT',N'Örnek','2090-01-01'
            FROM dbo.Ogrenciler o JOIN dbo.Kullanicilar u ON u.KullaniciID=o.KullaniciID
            WHERE u.Email='ece@example.invalid';
            DECLARE @exam int = SCOPE_IDENTITY();
            INSERT dbo.DenemeSonuclari (DenemeID,DersID,DogruSayisi,YanlisSayisi,BosSayisi)
            VALUES (@exam,@course,1000001,1,0);
            SET NOCOUNT OFF;
            """);
        var response = mvc.perform(get("/").param("tur", "AYT").with(user("ece@example.invalid").roles("OGRENCI")))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertTrue(response.contains("1000000.75"));
    }

    @Test
    @Transactional
    void editOwnStudent() throws Exception {
        var account = users.findByEmail("ece@example.invalid").orElseThrow();
        var student = students.findByKullanici_KullaniciId(account.getKullaniciId()).orElseThrow();
        String path = "/ogrenciler/" + student.getOgrenciId();
        mvc.perform(get(path).with(user("ada@example.invalid").roles("KOC")))
                .andExpect(status().isOk());
        mvc.perform(post(path).with(user("ada@example.invalid").roles("KOC")).with(csrf())
                .param("schoolId", student.getOkul().getOkulID().toString())
                .param("rank","3421").param("scoreType","SAY").param("department","Bilgisayar")
                .param("university","İTÜ")).andExpect(redirectedUrl(path));
        students.flush();
        assertEquals(3421, student.getHedefSiralama());
    }
}
