package com.ykskocluk.catalog;

import java.util.Arrays;
import java.util.Set;

public enum Subject {
    TURKCE("TYT", "Türkçe", 40),
    TEMEL_MATEMATIK("TYT", "Temel Matematik", 40),
    SOSYAL("TYT", "Sosyal Bilimler", 20),
    FEN("TYT", "Fen Bilimleri", 20),
    MATEMATIK("AYT", "Matematik", 40, "SAY", "EA"),
    FIZIK("AYT", "Fizik", 14, "SAY"),
    KIMYA("AYT", "Kimya", 13, "SAY"),
    BIYOLOJI("AYT", "Biyoloji", 13, "SAY"),
    EDEBIYAT("AYT", "Türk Dili ve Edebiyatı", 24, "EA", "SOZ"),
    TARIH_1("AYT", "Tarih-1", 10, "EA", "SOZ"),
    COGRAFYA_1("AYT", "Coğrafya-1", 6, "EA", "SOZ"),
    TARIH_2("AYT", "Tarih-2", 11, "SOZ"),
    COGRAFYA_2("AYT", "Coğrafya-2", 11, "SOZ"),
    FELSEFE("AYT", "Felsefe Grubu", 12, "SOZ"),
    DIN("AYT", "Din Kültürü ve Ahlak Bilgisi", 6, "SOZ");

    private final String type;
    private final String label;
    private final int questions;
    private final Set<String> tracks;

    Subject(String type, String label, int questions, String... tracks) {
        this.type = type;
        this.label = label;
        this.questions = questions;
        this.tracks = Set.of(tracks);
    }

    public String type() { return type; }
    public String label() { return label; }
    public int questions() { return questions; }

    public static boolean allows(String type, String label, String track) {
        return Arrays.stream(values()).anyMatch(s -> s.type.equals(type) && s.label.equals(label)
                && (s.tracks.isEmpty() || s.tracks.contains(track)));
    }
}
