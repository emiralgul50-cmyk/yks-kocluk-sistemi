package com.ykskocluk.student;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties={
    "spring.datasource.url=jdbc:h2:mem:registration;MODE=MSSQLServer;DB_CLOSE_DELAY=-1;INIT=CREATE SCHEMA IF NOT EXISTS dbo",
    "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.hikari.schema=DBO",
    "spring.jpa.properties.hibernate.default_schema=dbo",
    "spring.jpa.hibernate.ddl-auto=create"
})
class StudentRegistrationTest {
    @Autowired JdbcTemplate db;
    @Autowired PasswordEncoder encoder;
    @Autowired WebApplicationContext context;
    MockMvc mvc;
    final String coach = "coach@example.invalid";
    final String email = "new@example.invalid";
    final String password = "12345";

    @BeforeEach void setup() {
        assertEquals("REGISTRATION",db.queryForObject("SELECT DATABASE()",String.class));
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        db.execute("ALTER TABLE dbo.Kullanicilar ALTER COLUMN KayitTarihi SET DEFAULT CURRENT_TIMESTAMP");
        db.update("DELETE FROM dbo.Ogrenciler");
        db.update("DELETE FROM dbo.Koclar");
        db.update("DELETE FROM dbo.Kullanicilar");
        db.update("DELETE FROM dbo.Okullar");
        db.update("INSERT INTO dbo.Kullanicilar(Ad,Soyad,Email,SifreHash,Rol) VALUES ('Ada','Yalın',?,'unused','Koc')",coach);
        db.update("INSERT INTO dbo.Koclar(KocID,KullaniciID,UzmanlikAlani,DeneyimYili) SELECT 7,KullaniciID,'Test',1 FROM dbo.Kullanicilar");
        db.update("INSERT INTO dbo.Okullar(OkulID,OkulAdi,Il,Ilce,OkulTuru) VALUES(5,'Örnek Lise','İzmir','Konak','Anadolu')");
    }

    MockHttpServletRequestBuilder form(String mail, String rank) {
        return post("/ogrenciler/yeni").with(user(coach).roles("KOC"))
                .param("firstName","Deniz").param("lastName","Öz").param("email",mail)
                .param("password",password).param("grade","12").param("birthDate","2008-10-01")
                .param("schoolId","5").param("scoreType","SAY").param("university","İTÜ")
                .param("department","Bilgisayar").param("rank",rank)
                .param("coachId","99").param("role","Koc");
    }

    @Test void registerAndSignIn() throws Exception {
        mvc.perform(get("/ogrenciler").with(user(coach).roles("KOC"))).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("/ogrenciler/yeni")));
        mvc.perform(get("/ogrenciler/yeni").with(user(coach).roles("KOC"))).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("minlength="))))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Örnek Lise")));
        mvc.perform(form(email,"500").with(csrf())).andExpect(redirectedUrl("/ogrenciler"));
        var hash=db.queryForObject("""
            SELECT u.SifreHash FROM dbo.Kullanicilar u JOIN dbo.Ogrenciler o ON o.KullaniciID=u.KullaniciID
            WHERE u.Email=? AND u.Rol='Ogrenci' AND o.KocID=7 AND o.OkulID=5 AND o.HedefSiralama=500
            """,String.class,email);
        assertTrue(encoder.matches(password,hash));
        mvc.perform(post("/login").with(csrf()).param("username",email).param("password",password))
                .andExpect(redirectedUrl("/"));
        mvc.perform(form(email.toUpperCase(java.util.Locale.ROOT),"500").with(csrf()))
                .andExpect(model().attributeExists("problem"))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString(password))));
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM dbo.Ogrenciler",Integer.class));
    }

    @Test void updateRequiresAssignedCoach() throws Exception {
        mvc.perform(form(email,"500").with(csrf())).andExpect(redirectedUrl("/ogrenciler"));
        var id = db.queryForObject("SELECT OgrenciID FROM dbo.Ogrenciler", Integer.class);
        db.update("INSERT INTO dbo.Kullanicilar(Ad,Soyad,Email,SifreHash,Rol) VALUES ('Ali','Test','other@example.invalid','unused','Koc')");
        db.update("INSERT INTO dbo.Koclar(KocID,KullaniciID,UzmanlikAlani,DeneyimYili) SELECT 8,KullaniciID,'Test',1 FROM dbo.Kullanicilar WHERE Email='other@example.invalid'");
        String path = "/ogrenciler/" + id;
        for (String actor : new String[]{"other@example.invalid", coach}) {
            boolean owner = actor.equals(coach);
            mvc.perform(post(path).with(user(actor).roles("KOC")).with(csrf())
                    .param("schoolId","5").param("rank","321").param("scoreType","EA")
                    .param("department","Hukuk").param("university","Marmara"))
                    .andExpect(owner ? redirectedUrl(path) : status().isNotFound());
            assertEquals(owner ? 321 : 500, db.queryForObject(
                    "SELECT HedefSiralama FROM dbo.Ogrenciler WHERE OgrenciID=?", Integer.class, id));
        }
    }

    @Test void protectForm() throws Exception {
        mvc.perform(get("/ogrenciler/yeni").with(user(email).roles("OGRENCI"))).andExpect(status().isForbidden());
        mvc.perform(form(email,"100").with(csrf()).with(user(email).roles("OGRENCI"))).andExpect(status().isForbidden());
        mvc.perform(form(email,"100")).andExpect(status().isForbidden());
        mvc.perform(form(email,"0").with(csrf())).andExpect(model().attributeExists("problem"));
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM dbo.Kullanicilar",Integer.class));
    }

    @Test void rollsBackAccountWhenProfileFails() throws Exception {
        db.execute("ALTER TABLE dbo.Ogrenciler ADD CONSTRAINT test_rank CHECK(HedefSiralama<>777)");
        try {
            mvc.perform(form(email,"777").with(csrf())).andExpect(model().attributeExists("problem"));
            assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM dbo.Kullanicilar WHERE Email=?",Integer.class,email));
        } finally {
            db.execute("ALTER TABLE dbo.Ogrenciler DROP CONSTRAINT test_rank");
        }
    }
}
