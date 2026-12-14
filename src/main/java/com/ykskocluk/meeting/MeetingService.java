package com.ykskocluk.meeting;

import com.ykskocluk.studyplan.StudentAccess;
import static com.ykskocluk.studyplan.StudentAccess.*;
import java.net.URI;
import java.time.*;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class MeetingService {
    public record Form(int student, Integer id, String type, LocalDateTime start, LocalDateTime end,
                       String link, String note) {
        String checkedLink() {
            check(start != null && end != null && start.getYear() >= 1 && end.getYear() <= 9999
                    && end.isAfter(start) && start.getNano()%100==0 && end.getNano()%100==0,
                    "Geçerli bir zaman aralığı girin. Bitiş başlangıçtan sonra olmalı.");
            if ("Sesli".equals(type)) return null;
            check("Goruntulu".equals(type) && valid(link), "HTTPS ile başlayan bir zoom.us veya zoom.com bağlantısı girin.");
            return link;
        }
    }

    static boolean valid(String value) {
        if (value == null || value.length()>500 || !value.startsWith("https://")) return false;
        try {
            URI uri = URI.create(value);
            if (uri.getHost()==null || uri.getUserInfo()!=null || !uri.toASCIIString().equals(value)
                    || (uri.getPort()!=-1 && uri.getPort()!=443)) return false;
            String host = uri.getHost().toLowerCase(java.util.Locale.ROOT);
            return host.equals("zoom.us") || host.endsWith(".zoom.us")
                    || host.equals("zoom.com") || host.endsWith(".zoom.com");
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    public record Meeting(int id, String type, LocalDateTime start, LocalDateTime end,
                          String link, String status, String note) {
        public String label() { return "Sesli".equals(type) ? "Sesli" : "Görüntülü"; }
        public String display(LocalDateTime now) {
            return "Planlandi".equals(status) && !end.isAfter(now) ? "Süresi Geçti" : state();
        }
        public String state() {
            return switch(status) {
                case "Planlandi" -> "Planlandı";
                case "Tamamlandi" -> "Tamamlandı";
                default -> "İptal";
            };
        }
    }

    private final com.ykskocluk.notice.NoticeService notices;
    private final JdbcTemplate db;
    private final StudentAccess access;

    public MeetingService(JdbcTemplate db, StudentAccess access,
            com.ykskocluk.notice.NoticeService notices) {
        this.notices=notices;
        this.db = db;
        this.access = access;
    }

    public List<Meeting> list(int student) {
        var p = access.get(student);
        return db.query("""
            SELECT GorusmeID,GorusmeTuru,BaslangicZamani,BitisZamani,ZoomLink,Durum,GorusmeNotu
            FROM dbo.Gorusmeler WHERE OgrenciID=? AND KocID=? ORDER BY BaslangicZamani
            """, (r,i) -> new Meeting(r.getInt(1),r.getString(2),r.getTimestamp(3).toLocalDateTime(),
                r.getTimestamp(4).toLocalDateTime(),valid(r.getString(5)) ? r.getString(5) : null,
                r.getString(6),r.getString(7)),student,p.coachId());
    }

    public void save(Form f) {
        var p = access.get(f.student);
        p.requireCoach();
        String link = f.checkedLink();
        // Range locks also protect an empty interval until commit.
        int count = db.queryForObject("""
            SELECT COUNT(*) FROM dbo.Gorusmeler WITH (UPDLOCK,HOLDLOCK)
            WHERE (KocID=? OR OgrenciID=?) AND Durum<>'Iptal' AND GorusmeID<>?
              AND BaslangicZamani<? AND BitisZamani>?
            """, Integer.class,p.coachId(),f.student,f.id==null ? 0 : f.id,f.end,f.start);
        check(count == 0, "Bu saatlerde koçun veya öğrencinin başka bir görüşmesi var.");
        if (f.id == null) {
            db.update("""
                INSERT dbo.Gorusmeler (GorusmeTuru,BaslangicZamani,BitisZamani,ZoomLink,GorusmeNotu,OgrenciID,KocID)
                VALUES (?,?,?,?,?,?,?)
                """,f.type,f.start,f.end,link,f.note,f.student,p.coachId());
            notices.send(p.peer(),"new-"+java.util.UUID.randomUUID(),"Yeni görüşme",f.start.toString(),"/meetings?student="+f.student);
        } else {
            boolean rescheduled=db.queryForObject("""
                SELECT COUNT(*) FROM dbo.Gorusmeler WITH(UPDLOCK) WHERE GorusmeID=? AND KocID=? AND OgrenciID=?
                AND (BaslangicZamani<>? OR BitisZamani<>?)
                """,Integer.class,f.id,p.coachId(),f.student,f.start,f.end)>0;
            changed(db.update("""
                UPDATE dbo.Gorusmeler SET GorusmeTuru=?,BaslangicZamani=?,BitisZamani=?,ZoomLink=?,GorusmeNotu=?
                WHERE OgrenciID=? AND KocID=? AND GorusmeID=? AND Durum='Planlandi'
                """,f.type,f.start,f.end,link,f.note,f.student,p.coachId(),f.id));
            if(rescheduled) both(p,"Görüşme saati değişti",f.start.toString());
        }
    }

    public void update(int student, int id, String action, String note) {
        var p = access.get(student);
        p.requireCoach();
        if ("note".equals(action)) {
            changed(db.update("UPDATE dbo.Gorusmeler SET GorusmeNotu=? WHERE OgrenciID=? AND KocID=? AND GorusmeID=?",
                    note,student,p.coachId(),id));
            return;
        }
        check("cancel".equals(action) || "finish".equals(action), "Geçersiz işlem.");
        changed(db.update("""
            UPDATE dbo.Gorusmeler SET Durum=? WHERE OgrenciID=? AND KocID=? AND GorusmeID=? AND Durum='Planlandi'
            ""","cancel".equals(action) ? "Iptal" : "Tamamlandi",student,p.coachId(),id));
        if("cancel".equals(action)) both(p,"Görüşme iptal edildi","Görüşme no. "+id);
    }

    private void both(StudentAccess.Pair p,String title,String detail) {
        String key="meeting-"+java.util.UUID.randomUUID();
        for(int uid:new int[]{p.me(),p.peer()}) notices.send(uid,key,title,detail,"/meetings?student="+p.student());
    }
}
