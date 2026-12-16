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

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:login;MODE=MSSQLServer",
    "spring.datasource.driver-class-name=org.h2.Driver","spring.jpa.hibernate.ddl-auto=create"})
class LoginFinalTest {
    @Autowired WebApplicationContext context;
    MockMvc mvc;
    @BeforeEach void setup() {
        mvc=MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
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

    @Test void studentCannotDeleteOrBypassCsrf() throws Exception {
        var student=user("ece@example.invalid").roles("OGRENCI");
        mvc.perform(post("/denemeler/sil").with(student).with(csrf())).andExpect(status().isForbidden());
        for(String path:java.util.List.of("/study-plans/actions","/denemeler/kaydet","/bildirimler/0","/tasks/selected"))
            mvc.perform(post(path).with(student)).andExpect(status().isForbidden());
    }
}
