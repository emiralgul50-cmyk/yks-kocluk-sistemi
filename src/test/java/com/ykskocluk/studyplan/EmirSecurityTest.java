package com.ykskocluk.studyplan;

import com.ykskocluk.dashboard.PanelAccount;
import com.ykskocluk.security.WebSecurity;
import com.ykskocluk.user.entity.Kullanici;
import com.ykskocluk.user.repository.KullaniciRepository;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.mock.web.MockHttpSession;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.ykskocluk.message.MessageController;
import com.ykskocluk.message.MessageService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.spring6.view.ThymeleafViewResolver;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringJUnitWebConfig(EmirSecurityTest.Web.class)
class EmirSecurityTest {
    @org.springframework.boot.test.context.TestConfiguration
    @EnableWebMvc
    @EnableWebSecurity
    @Import({WebSecurity.class, ModuleAdvice.class, MessageController.class})
    static class Web {
        @Bean ThymeleafViewResolver views() {
            var templates = new ClassLoaderTemplateResolver();
            templates.setPrefix("templates/");
            templates.setSuffix(".html");
            templates.setCharacterEncoding("UTF-8");
            var engine = new SpringTemplateEngine();
            engine.setTemplateResolver(templates);
            var views = new ThymeleafViewResolver();
            views.setTemplateEngine(engine);
            views.setCharacterEncoding("UTF-8");
            return views;
        }
    }

    @MockitoBean KullaniciRepository users;

    @ParameterizedTest
    @CsvSource({"Koc,KOC", "Ogrenci,OGRENCI"})
    void panelLoginAndLogout(String role, String authority, @Autowired WebApplicationContext context,
                             @Autowired BCryptPasswordEncoder encoder) throws Exception {
        var mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        String email = "test@example.org";
        String secret = java.util.UUID.randomUUID().toString();
        var account = mock(Kullanici.class);
        when(account.getEmail()).thenReturn(email);
        when(account.getRol()).thenReturn(role);
        when(account.getSifreHash()).thenReturn(encoder.encode(secret));
        when(users.findByEmail(email)).thenReturn(java.util.Optional.of(account));
        var result = mvc.perform(post("/login").with(csrf()).param("username", email).param("password", secret))
                .andExpect(authenticated().withUsername(email).withRoles(authority))
                .andExpect(redirectedUrl("/")).andReturn();
        var session = (MockHttpSession) result.getRequest().getSession(false);
        when(lookup.current(any())).thenReturn(new PanelAccount("Test","Hesabı",role.equals("Koc"),2));
        when(access.choices()).thenReturn(List.of(new StudentAccess.Pair(3,2,4,5,"Ece",role.equals("Koc"))));
        mvc.perform(get("/messages").session(session)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Test Hesabı")));
        mvc.perform(post("/logout").session(session).with(csrf())).andExpect(redirectedUrl("/login?logout"));
        assertTrue(session.isInvalid());
        for (String path : List.of("/meetings","/messages","/tasks","/study-plans")) {
            mvc.perform(get(path)).andExpect(redirectedUrl("/login"));
        }
    }

    @MockitoBean PanelAccount.Lookup lookup;
    @MockitoBean StudentAccess access;
    @MockitoBean MessageService messages;

    @Test void protectedPost(@Autowired WebApplicationContext context) throws Exception {
        var mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        when(lookup.current(any())).thenReturn(new PanelAccount("Test","Koç",true,2));
        var login = user("coach@example.org");
        when(access.choices()).thenReturn(List.of(new StudentAccess.Pair(3,2,4,5,"Ece",true)));
        mvc.perform(get("/messages").with(login)).andExpect(status().isOk())
                .andExpect(content().string(containsString("name=\"_csrf\"")));
        mvc.perform(post("/messages").with(login).param("student","3").param("recipient","5")
                .param("body","Merhaba")).andExpect(status().isForbidden());
        mvc.perform(post("/messages").with(login).with(csrf()).param("student","9").param("recipient","5")
                .param("body","Merhaba")).andExpect(status().isForbidden());
        verify(messages,never()).send(anyInt(),anyInt(),anyString());
        mvc.perform(post("/messages").with(login).with(csrf()).param("student","3").param("recipient","5")
                .param("body","Merhaba")).andExpect(status().is3xxRedirection());
        verify(messages).send(3,5,"Merhaba");
    }
}
