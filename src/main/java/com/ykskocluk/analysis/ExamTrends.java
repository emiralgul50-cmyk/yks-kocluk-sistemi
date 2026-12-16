package com.ykskocluk.analysis;

import com.ykskocluk.exam.ExamService.Entry;
import com.ykskocluk.exam.ExamService.Score;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public final class ExamTrends {
    private ExamTrends() {}

    public static Map<String, ?> chart(List<Entry> history) {
        var subjects = history.stream().flatMap(entry -> entry.scores().stream()).map(Score::subject)
                .distinct().sorted().toList();
        return Map.of(
                "labels", history.stream().map(entry -> entry.exam().date() + " · " + entry.exam().name()).toList(),
                "totals", history.stream().map(entry -> entry.scores().isEmpty() ? null : entry.net()).toList(),
                "courses", subjects.stream().map(subject -> Map.of("name", subject,
                        "limit", history.stream().flatMap(e->e.scores().stream()).filter(s->s.subject().equals(subject))
                            .map(Score::result).mapToInt(r->r.correct()+r.wrong()+r.blank()).max().orElse(40),
                        "nets", history.stream().map(entry -> net(entry, subject)).toList())).toList());
    }

    private static BigDecimal net(Entry entry, String subject) {
        return entry.scores().stream().filter(score -> score.subject().equals(subject))
                .map(Score::net).findFirst().orElse(null);
    }
}
