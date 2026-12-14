package com.ykskocluk.exam;

import com.ykskocluk.analysis.ExamTrends;
import com.ykskocluk.catalog.Subject;
import com.ykskocluk.exam.ExamService.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;

class ExamRulesTest {
    @Test
    void netHasExactQuarterPrecisionAndCanBeNegative() {
        var result = new ExamResult(1, 26, 6, 8);
        result.validate(40);
        assertEquals(new BigDecimal("24.50"), result.net());
        assertEquals(new BigDecimal("-2.25"), new ExamResult(1, 0, 9, 31).net());
    }

    @Test
    void invalidAnswersAreRejected() {
        assertThrows(ResponseStatusException.class, () -> new ExamResult(1, -1, 6, 35).validate(40));
        assertThrows(ResponseStatusException.class, () -> new ExamResult(1, 26, 6, 7).validate(40));
        assertThrows(ResponseStatusException.class, () -> new ExamResult(1, 26, null, 8).validate(40));
        assertThrows(ResponseStatusException.class,
                () -> new ExamResult(1, Integer.MAX_VALUE, Integer.MAX_VALUE, 42).validate(40));
    }

    @ParameterizedTest
    @CsvSource({
        "TYT, Türkçe, SOZ, true", "AYT, Fizik, SAY, true", "AYT, Fizik, EA, false",
        "AYT, Matematik, EA, true", "AYT, Matematik, SOZ, false",
        "AYT, Tarih-1, EA, true", "AYT, Tarih-2, EA, false", "AYT, Tarih-2, SOZ, true",
        "AYT, Türk Dili ve Edebiyatı, SAY, false", "YDT, İngilizce, SOZ, false"
    })
    void courseAvailability(String type, String course, String track, boolean expected) {
        assertEquals(expected, Subject.allows(type, course, track));
    }

    @Test
    void missingSubjectResultsRemainGapsInTrend() {
        var first = new Exam(1, "Başlangıç", "Örnek", LocalDate.of(2026, 11, 8), ExamType.TYT);
        var second = new Exam(2, "İzleme", "Örnek", first.date().plusWeeks(1), ExamType.TYT);
        var net = new Score(1, "Türkçe", new ExamResult(1, 20, 12, 8));
        var series = ExamTrends.chart(List.of(new Entry(first, List.of(net)), new Entry(second, List.of())));
        assertEquals(List.of("2026-11-08 · Başlangıç", "2026-11-15 · İzleme"), series.get("labels"));
        var totals = (List<?>) series.get("totals");
        assertEquals(new BigDecimal("17.00"), totals.getFirst());
        assertNull(totals.getLast());
        var course = (java.util.Map<?, ?>) ((List<?>) series.get("courses")).getFirst();
        assertNull(((List<?>) course.get("nets")).getLast());
    }
}
