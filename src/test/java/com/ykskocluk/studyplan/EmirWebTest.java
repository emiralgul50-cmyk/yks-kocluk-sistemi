package com.ykskocluk.studyplan;

import com.ykskocluk.dashboard.PanelAccount;

import com.ykskocluk.meeting.*;
import com.ykskocluk.message.*;
import com.ykskocluk.task.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.spring6.view.ThymeleafViewResolver;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.containsString;

class EmirWebTest {
    @ParameterizedTest
    @ValueSource(booleans={true,false})
    void rendersModules(boolean coach) throws Exception {
        var lookup = mock(PanelAccount.Lookup.class);
        when(lookup.current(any())).thenReturn(new PanelAccount("Test","Hesabı",coach,3));
        var access = mock(StudentAccess.class);
        var meetings = mock(MeetingService.class);
        var messages = mock(MessageService.class);
        var plans = mock(PlanService.class);
        var tasks = mock(TaskService.class);
        var catalog = mock(Catalog.class);
        var day = LocalDate.of(2026,12,7);
        when(access.choices()).thenReturn(List.of(new StudentAccess.Pair(3,2,4,5,"Ece",coach)));
        if(coach){
            when(access.choices()).thenReturn(List.of(new StudentAccess.Pair(3,2,4,5,"Ece",true),
                    new StudentAccess.Pair(4,2,4,6,"Can",true)));
            when(meetings.list(4)).thenReturn(List.of(new MeetingService.Meeting(17,"Sesli",
                    day.atTime(16,0),day.atTime(17,0),null,"Planlandi","İkinci")));
        }
        when(meetings.list(3)).thenReturn(List.of(new MeetingService.Meeting(1,"Sesli",
                day.atTime(14,0),day.atTime(15,0),null,"Planlandi","Not")));
        when(messages.history(3)).thenReturn(List.of(new MessageService.Message(1,false,
                "<script>alert(1)</script>",day.atStartOfDay(),false)));
        when(messages.unread(3)).thenReturn(Map.of(5,1));
        when(plans.list(3)).thenReturn(List.of(new PlanService.Plan(1,"Hafta",day,day.plusDays(6),"")));
        when(tasks.list(3)).thenReturn(List.of(new TaskService.Task(1,1,2,3,"Test",day,20,30,true,"TYT","Oran")));
        when(catalog.topics()).thenReturn(List.of(new Catalog.Topic(3,2,"TYT","Oran")));

        var resolver = new ClassLoaderTemplateResolver();
        resolver.setPrefix("templates/");
        resolver.setSuffix(".html");
        resolver.setCharacterEncoding("UTF-8");
        var engine = new SpringTemplateEngine();
        engine.setTemplateResolver(resolver);
        var views = new ThymeleafViewResolver();
        views.setTemplateEngine(engine);
        views.setCharacterEncoding("UTF-8");
        var mvc = MockMvcBuilders.standaloneSetup(new MeetingController(meetings),
                new MessageController(messages),new PlanController(plans,tasks),
                new TaskController(tasks,plans,catalog)).setControllerAdvice(new ModuleAdvice(access,lookup))
                .setViewResolvers(views).build();
        mvc.perform(get("/meetings"))
                .andExpect(content().string(containsString("Test Hesabı")))
                .andExpect(content().string(containsString("aria-current=\"page\"")))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Sesli")));
        var html=mvc.perform(get("/meetings")).andReturn().getResponse().getContentAsString();
        org.junit.jupiter.api.Assertions.assertEquals(coach,html.contains("data-id=\"17\" data-student=\"4\""));
        org.junit.jupiter.api.Assertions.assertEquals(coach,html.contains("id=\"meetingActions\""));
        mvc.perform(get("/messages")).andExpect(content().string(containsString("&lt;script&gt;")));
        mvc.perform(get("/study-plans")).andExpect(content().string(containsString("%100")));
        mvc.perform(get("/tasks")).andExpect(content().string(containsString(coach?"Düzenle":"Geri al")));
        mvc.perform(get("/messages?student=9")).andExpect(status().isForbidden());
        mvc.perform(post("/meetings").param("student","3").param("type","Sesli")
                .param("start","2026-12-07T14:00").param("end","2026-12-07T15:00"))
                .andExpect(status().is3xxRedirection());
        verify(meetings).save(new MeetingService.Form(3,null,"Sesli",day.atTime(14,0),day.atTime(15,0),null,null));
        mvc.perform(post("/messages").param("student","3").param("recipient","5")
                .param("sender","999").param("body","Merhaba")).andExpect(status().is3xxRedirection());
        verify(messages).send(3,5,"Merhaba");
        mvc.perform(post("/study-plans").param("student","3").param("title","Hafta")
                .param("start","2026-12-07").param("end","2026-12-13")).andExpect(status().is3xxRedirection());
        verify(plans).save(new PlanService.Form(3,null,"Hafta",day,day.plusDays(6),null));
        mvc.perform(post("/tasks").param("student","3").param("title","Test").param("id","")
                .param("plan","1").param("course","2").param("topic","3").param("day","2026-12-07")
                .param("questions","20").param("minutes","30")).andExpect(status().is3xxRedirection());
        verify(tasks).save(new TaskService.Form(3,null,1,2,3,"Test",day,20,30));
        mvc.perform(post("/tasks/complete").param("student","3").param("id","1").param("done","false"))
                .andExpect(status().is3xxRedirection());
        verify(tasks).complete(3,1,false);
        mvc.perform(post("/tasks/complete").param("student","3").param("id","1").param("done","x"))
                .andExpect(status().isBadRequest()).andExpect(content().string(containsString("Zorunlu alanları")));
        mvc.perform(post("/study-plans").param("student","3").param("start","2026-02-30")
                .param("end","2026-03-06")).andExpect(status().isBadRequest());
        for (String endpoint : List.of("/meetings","/messages","/study-plans","/tasks")) {
            mvc.perform(get(endpoint).param("student","9")).andExpect(status().isForbidden());
        }
        when(access.choices()).thenReturn(List.of());
        mvc.perform(get("/tasks")).andExpect(content().string(containsString("Hesap eşleşmesi bulunamadı")));
    }
}
