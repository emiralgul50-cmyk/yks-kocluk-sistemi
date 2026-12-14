package com.ykskocluk.exam;

import java.math.BigDecimal;

import static com.ykskocluk.studyplan.StudentAccess.check;

public record ExamResult(int course, Integer correct, Integer wrong, Integer blank) {
    public boolean empty() {
        return correct == null && wrong == null && blank == null;
    }

    public ExamResult calculate(int total) {
        if (empty()) return this;
        check(correct != null && wrong != null && correct >= 0 && wrong >= 0 &&
                (long) correct + wrong <= total, "Doğru ve yanlış sayılarını kontrol edin.");
        var computed = new ExamResult(course, correct, wrong, total - correct - wrong);
        check(blank == null || blank.equals(computed.blank()), "Boş soru sayısı tutarsız.");
        computed.validate(total);
        return computed;
    }

    public void validate(int questions) {
        check(correct != null && wrong != null && blank != null, "Dersin üç sonucunu da girin.");
        check(correct >= 0 && wrong >= 0 && blank >= 0, "Doğru, yanlış ve boş negatif olamaz.");
        check((long) correct + wrong + blank == questions, "Doğru, yanlış ve boş toplamı dersin soru sayısına eşit olmalı.");
    }

    public BigDecimal net() {
        return BigDecimal.valueOf(4L * correct - wrong).divide(BigDecimal.valueOf(4)).setScale(2);
    }
}
