package com.ykskocluk.dashboard;

import com.ykskocluk.student.repository.OgrenciRepository;
import com.ykskocluk.user.repository.KullaniciRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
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
