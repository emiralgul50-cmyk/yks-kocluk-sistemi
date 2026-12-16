package com.ykskocluk.user;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties={
    "spring.datasource.url=jdbc:h2:mem:profiles;MODE=MSSQLServer;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver","spring.jpa.hibernate.ddl-auto=create"})
@Transactional
@Sql(statements={"CREATE SCHEMA IF NOT EXISTS dbo",
    "CREATE SYNONYM IF NOT EXISTS dbo.Kullanicilar FOR PUBLIC.Kullanicilar",
    "CREATE SYNONYM IF NOT EXISTS dbo.Koclar FOR PUBLIC.Koclar",
    "CREATE SYNONYM IF NOT EXISTS dbo.Ogrenciler FOR PUBLIC.Ogrenciler"})
@Sql("/repository.sql")
class ProfileTest {
    @Autowired WebApplicationContext context;
    MockMvc mvc;

    @BeforeEach void setup() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @Test void loginRequired() throws Exception {
        mvc.perform(get("/profil")).andExpect(redirectedUrl("/login"));
    }

    @Test void coachOverview() throws Exception {
        mvc.perform(get("/profil").with(user("ada@example.invalid").roles("KOC")))
                .andExpect(status().isOk()).andExpect(model().attribute("total",2L))
                .andExpect(content().string(containsString("Koçluk bilgilerim")))
                .andExpect(content().string(not(containsString("Okulum ve hedeflerim"))));
    }

    @Test void studentCannotSelectAnotherProfile() throws Exception {
        mvc.perform(get("/profil?student=2&id=2").with(user("ece@example.invalid").roles("OGRENCI")))
                .andExpect(status().isOk()).andExpect(model().attribute("email","ece@example.invalid"))
                .andExpect(model().attribute("mentor","Ada Yalın"))
                .andExpect(content().string(containsString("İTÜ")))
                .andExpect(content().string(not(containsString("Marmara"))))
                .andExpect(content().string(not(containsString("Koçluk bilgilerim"))));
    }
}
