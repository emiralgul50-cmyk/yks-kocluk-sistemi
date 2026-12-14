package com.ykskocluk.catalog;

import java.util.List;

final class StandardTopics {
    static int rank(String subject,String name) {
        int i=of(subject).indexOf(name);
        return i<0?Integer.MAX_VALUE:i;
    }
    static List<String> of(String subject) {
        String names=switch(subject) {
            case "TYT Temel Matematik" -> "Temel Kavramlar,Sayı Basamakları,Bölme ve Bölünebilme,EBOB ve EKOK,Rasyonel Sayılar,Basit Eşitsizlikler,Mutlak Değer,Üslü Sayılar,Köklü Sayılar,Çarpanlara Ayırma,Oran ve Orantı,Denklemler,Problemler,Kümeler,Mantık,Fonksiyonlar,Polinomlar,Permütasyon,Kombinasyon,Olasılık,İstatistik,Doğruda Açılar,Üçgenler,Çokgenler,Dörtgenler,Çember ve Daire,Analitik Geometri,Katı Cisimler";
            case "TYT Türkçe" -> "Sözcükte Anlam,Cümlede Anlam,Paragraf,Ses Bilgisi,Yazım Kuralları,Noktalama İşaretleri,Sözcükte Yapı,Sözcük Türleri,Fiiller,Fiilimsiler,Cümlenin Ögeleri,Cümle Türleri,Anlatım Bozuklukları";
            case "TYT Sosyal Bilimler" -> "Tarih Bilimi,İlk Çağ,Türk Tarihi,Osmanlı Tarihi,Millî Mücadele,Atatürk İlkeleri,Harita Bilgisi,İklim,Nüfus ve Göç,Doğal Afetler,Felsefeye Giriş,Bilgi Felsefesi,Ahlak Felsefesi,İnanç ve İbadet";
            case "TYT Fen Bilimleri" -> "Madde ve Özellikleri,Hareket ve Kuvvet,İş ve Enerji,Isı ve Sıcaklık,Basınç,Elektrik,Dalgalar,Optik,Atom ve Periyodik Sistem,Kimyasal Türler,Karışımlar,Asitler ve Bazlar,Canlıların Temel Bileşenleri,Hücre,Canlıların Sınıflandırılması,Hücre Bölünmeleri,Kalıtım,Ekoloji,Çevre Sorunları";
            case "AYT Matematik" -> "Fonksiyonlar,Polinomlar,İkinci Dereceden Denklemler,Karmaşık Sayılar,Parabol,Eşitsizlikler,Trigonometri,Logaritma,Diziler,Limit,Süreklilik,Türev,İntegral,Olasılık,Analitik Geometri,Çember ve Daire,Katı Cisimler";
            case "AYT Fizik" -> "Vektörler,Kuvvet ve Hareket,Atışlar,İtme ve Momentum,Tork ve Denge,Elektrik ve Manyetizma,Çembersel Hareket,Basit Harmonik Hareket,Dalga Mekaniği,Atom Fiziği,Modern Fizik";
            case "AYT Kimya" -> "Modern Atom Teorisi,Gazlar,Çözeltiler,Tepkimelerde Enerji,Tepkime Hızı,Kimyasal Denge,Asit Baz Dengesi,Çözünürlük Dengesi,Elektrokimya,Organik Kimya";
            case "AYT Biyoloji" -> "Sinir Sistemi,Endokrin Sistem,Duyu Organları,Destek ve Hareket,Sindirim,Dolaşım,Solunum,Boşaltım,Üreme,Komünite ve Popülasyon,Genden Proteine,Fotosentez,Kemosentez,Hücresel Solunum,Bitki Biyolojisi";
            case "AYT Türk Dili ve Edebiyatı" -> "Şiir Bilgisi,Edebî Sanatlar,Metin Türleri,Destanlar,Halk Edebiyatı,Divan Edebiyatı,Tanzimat,Servetifünun,Fecr-i Âti,Millî Edebiyat,Cumhuriyet Edebiyatı,Dünya Edebiyatı";
            case "AYT Tarih-1","AYT Tarih-2" -> "İlk Uygarlıklar,İlk Türk Devletleri,İslam Tarihi,Selçuklular,Osmanlı Devleti,Millî Mücadele,Atatürk Dönemi,Çağdaş Türk ve Dünya Tarihi";
            case "AYT Coğrafya-1","AYT Coğrafya-2" -> "Ekosistemler,Nüfus Politikaları,Şehirler,Ekonomik Faaliyetler,Türkiye Ekonomisi,Küresel Ticaret,Bölgeler ve Ülkeler,Çevre Sorunları";
            case "AYT Felsefe Grubu" -> "Varlık Felsefesi,Bilgi Felsefesi,Ahlak Felsefesi,Felsefe Tarihi,Psikoloji,Sosyoloji,Mantık";
            case "AYT Din Kültürü ve Ahlak Bilgisi" -> "Bilgi ve İnanç,İbadet,Ahlak ve Değerler,İslam Düşüncesi,Dünya Dinleri";
            default -> "";
        };
        return names.isEmpty()?List.of():List.of(names.split(","));
    }
}
