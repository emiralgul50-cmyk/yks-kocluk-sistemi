package com.ykskocluk.notice;

import com.ykskocluk.studyplan.SessionEmail;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.scheduling.annotation.*;
import org.springframework.beans.factory.annotation.Value;
import java.util.*;
import static com.ykskocluk.studyplan.StudentAccess.*;

@Service
@EnableScheduling
@Transactional
public class NoticeService {
    private final JdbcTemplate db;
    private final SessionEmail session;
    @Value("${yks.reminder.minutes:30}") int minutes;
    public NoticeService(JdbcTemplate db,SessionEmail session) { this.db=db;this.session=session; }

    public boolean ready() {
        return Boolean.TRUE.equals(db.queryForObject(
            "SELECT CASE WHEN OBJECT_ID('dbo.Bildirimler','U') IS NULL THEN 0 ELSE 1 END",Boolean.class));
    }

    public void send(int user,String key,String title,String detail,String link) {
        if(!ready()) return;
        db.update("""
            INSERT dbo.Bildirimler(KullaniciID,Olay,Baslik,Detay,Hedef)
            SELECT ?,?,?,?,? WHERE NOT EXISTS(SELECT 1 FROM dbo.Bildirimler WITH(UPDLOCK,HOLDLOCK)
            WHERE KullaniciID=? AND Olay=?)
            """,user,key,title,detail,link,user,key);
    }

    public void reverseBatch(int user,int student,int plan,int firstTask) {
        if(!ready()) return;
        db.update("""
            UPDATE dbo.Bildirimler SET Baslik=N'İşlem geri alındı',Detay=N'Görev kopyalama işlemi geri alındı.',
                Okundu=1,Hedef=? WHERE KullaniciID=? AND Olay=? AND Hedef=?
            ""","/tasks?student="+student,user,"batch-"+firstTask,"/tasks?student="+student+"&plan="+plan);
    }

    @Scheduled(fixedDelay=60000,initialDelay=60000)
    public void remind() {
        if(!ready()) return;
        db.update("""
            INSERT dbo.Bildirimler(KullaniciID,Olay,Baslik,Detay,Hedef)
            SELECT v.uid,k.eventKey,N'Görüşme yaklaşıyor',CONVERT(varchar(16),g.BaslangicZamani,120),
                CONCAT('/meetings?student=',g.OgrenciID)
            FROM dbo.Gorusmeler g JOIN dbo.Ogrenciler o ON o.OgrenciID=g.OgrenciID AND o.KocID=g.KocID
            JOIN dbo.Koclar c ON c.KocID=g.KocID
            CROSS APPLY (VALUES(o.KullaniciID),(c.KullaniciID)) v(uid)
            CROSS APPLY (VALUES(CONCAT('soon-',g.GorusmeID,'-',CONVERT(varchar(33),g.BaslangicZamani,126)))) k(eventKey)
            WHERE g.Durum='Planlandi' AND g.BaslangicZamani>SYSDATETIME()
            AND g.BaslangicZamani<=DATEADD(minute,?,SYSDATETIME())
            AND NOT EXISTS(SELECT 1 FROM dbo.Bildirimler WITH(UPDLOCK,HOLDLOCK)
                WHERE KullaniciID=v.uid AND Olay=k.eventKey)
            """,minutes);
    }

    public record Item(long id,String title,String detail,String link,String date,boolean read) {}
    public record Inbox(boolean available,int unread,List<Item> items) {}
    public Inbox inbox() {
        String email=session.current();
        if(!ready())return new Inbox(false,0,List.of());
        var rows=db.query("""
            SELECT n.BildirimID,n.Baslik,n.Detay,n.Hedef,n.Zaman,n.Okundu FROM dbo.Bildirimler n
            JOIN dbo.Kullanicilar u ON u.KullaniciID=n.KullaniciID WHERE u.Email=? ORDER BY n.BildirimID DESC
            """,(r,i)->new Item(r.getLong(1),r.getString(2),r.getString(3),r.getString(4),
                r.getTimestamp(5).toLocalDateTime().format(java.time.format.DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm",Locale.forLanguageTag("tr"))),
                r.getBoolean(6)),email);
        return new Inbox(true,(int)rows.stream().filter(x->!x.read()).count(),rows);
    }

    public void mark(long id) {
        check(id>=0 && ready(),"Bildirimler kullanılamıyor.");
        int count=db.update("""
            UPDATE dbo.Bildirimler SET Okundu=1
            WHERE KullaniciID=(SELECT KullaniciID FROM dbo.Kullanicilar WHERE Email=?)
            AND ((?=0 AND Okundu=0) OR BildirimID=?)
            """,session.current(),id,id);
        if(id!=0) changed(count);
    }
}
