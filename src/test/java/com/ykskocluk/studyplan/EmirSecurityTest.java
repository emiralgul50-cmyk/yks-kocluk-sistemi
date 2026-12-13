package com.ykskocluk.studyplan;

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
    @Import({ModuleAdvice.class, MessageController.class})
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

    @MockitoBean StudentAccess access;
    @MockitoBean MessageService messages;

    @Test void protectedPost(@Autowired WebApplicationContext context) throws Exception {
        var mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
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
