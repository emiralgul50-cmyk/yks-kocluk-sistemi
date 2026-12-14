package com.ykskocluk.exam;

import com.ykskocluk.catalog.CatalogController;
import com.ykskocluk.catalog.CatalogService;
import com.ykskocluk.catalog.CatalogService.Course;
import com.ykskocluk.dashboard.PanelAccount;
import com.ykskocluk.exam.ExamService.*;
import com.ykskocluk.studyplan.ModuleAdvice;
import com.ykskocluk.studyplan.StudentAccess;
import com.ykskocluk.task.Catalog;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.spring6.view.ThymeleafViewResolver;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ExamWebTest {
    private final ExamService exams = mock(ExamService.class);
    private final StudentAccess access = mock(StudentAccess.class);
    private final PanelAccount.Lookup accounts = mock(PanelAccount.Lookup.class);
    private final CatalogService catalog = mock(CatalogService.class);
    private final LocalDate day = LocalDate.of(2026, 11, 15);
    private final ExamResult result = new ExamResult(4, 26, 6, 8);
    private final Course course = new Course(4, "Matematik", "AYT", 40);
    private final Exam exam = new Exam(2, "AYT <Test>", "Örnek Yayın", day, ExamType.AYT);

    private MockMvc mvc(boolean coach) {
        when(accounts.current(any())).thenReturn(new PanelAccount("Örnek", "Hesap", coach, 1));
        when(access.choices()).thenReturn(List.of(new StudentAccess.Pair(1, 1, 1, 2, "Ece", coach)));
        when(exams.history(1, ExamType.AYT)).thenReturn(List.of(new Entry(exam, List.of(new Score(2, course.name(), result)))));
        when(exams.editor(1, 2, null)).thenReturn(new Editor(exam, List.of(course), Map.of(4, result), List.of()));
        when(catalog.courses()).thenReturn(List.of(course));
        when(catalog.topics()).thenReturn(List.of(new Catalog.Topic(5, 4, "AYT Matematik", "Fonksiyonlar")));
        var resolver = new ClassLoaderTemplateResolver();
        resolver.setPrefix("templates/");
        resolver.setSuffix(".html");
        resolver.setCharacterEncoding("UTF-8");
        var engine = new SpringTemplateEngine();
        engine.setTemplateResolver(resolver);
        var views = new ThymeleafViewResolver();
        views.setTemplateEngine(engine);
        views.setCharacterEncoding("UTF-8");
        return MockMvcBuilders.standaloneSetup(new ExamController(exams), new CatalogController(catalog))
                .setControllerAdvice(new ModuleAdvice(access, accounts)).setViewResolvers(views).build();
    }

    @Test
    void studentHistoryRendersScoresAndHidesCoachControls() throws Exception {
        var mvc = mvc(false);
        mvc.perform(get("/denemeler").param("type", "AYT"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("24,50 net")))
                .andExpect(content().string(containsString("AYT &lt;Test&gt;")))
                .andExpect(content().string(containsString("exam-course-net")))
                .andExpect(content().string(containsString("+ Deneme Sonucu Gir")))
                .andExpect(content().string(not(containsString("/denemeler/sil"))));
        mvc.perform(get("/denemeler").param("student", "2")).andExpect(status().isForbidden());
    }

    @Test
    void studentCanSubmitOwnExamOnly() throws Exception {
        var mvc=mvc(false);
        mvc.perform(get("/denemeler/form").param("student","1").param("id","2")).andExpect(status().isOk());
        mvc.perform(post("/denemeler/kaydet").param("student","2")).andExpect(status().isForbidden());
        mvc.perform(post("/denemeler/kaydet").param("student","1")
                .param("name",exam.name()).param("publisher",exam.publisher()).param("date",day.toString())
                .param("type","AYT").param("results[0].course","4").param("results[0].correct","26")
                .param("results[0].wrong","6").param("results[0].blank","8")).andExpect(status().is3xxRedirection());
        verify(exams).save(1,null,new Form(exam.name(),exam.publisher(),day,ExamType.AYT,List.of(result)));
    }

    @Test
    void formRendersAndBindsIndexedResults() throws Exception {
        var mvc = mvc(true);
        mvc.perform(get("/denemeler/form").param("student", "1").param("id", "2"))
                .andExpect(status().isOk()).andExpect(content().string(containsString("results[0].wrong")));
        mvc.perform(post("/denemeler/kaydet").param("student", "1").param("id", "2")
                .param("name", exam.name()).param("publisher", exam.publisher()).param("date", day.toString())
                .param("type", "AYT").param("results[0].course", "4").param("results[0].correct", "26")
                .param("results[0].wrong", "6").param("results[0].blank", "8"))
                .andExpect(status().is3xxRedirection());
        verify(exams).save(1, 2, new Form(exam.name(), exam.publisher(), day, ExamType.AYT, List.of(result)));
    }

    @Test
    void unmappedCourseCanOmitTrackAttribute() throws Exception {
        var app=mvc(true);
        when(catalog.courses()).thenReturn(List.of(new Course(15,"Din Kültürü / İlave Felsefe","AYT",6)));
        app.perform(get("/katalog")).andExpect(status().isOk())
            .andExpect(content().string(containsString("İlave Felsefe")))
            .andExpect(content().string(not(containsString("data-fields="))));
    }

    @Test
    void catalogRendersSelectedCourseAndSharedTopics() throws Exception {
        mvc(true).perform(get("/katalog").param("course", "4")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Fonksiyonlar")))
                .andExpect(content().string(containsString("Eksik standart dersleri ekle")));
    }
}
