package com.ykskocluk.notice;

import org.junit.jupiter.api.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;

class InboxFinalTest {
    final JdbcTemplate db=new JdbcTemplate(new DriverManagerDataSource(
            "jdbc:h2:mem:"+java.util.UUID.randomUUID()+";MODE=MSSQLServer;DB_CLOSE_DELAY=-1"));
    final NoticeService service=new NoticeService(db,()->"a@example.invalid"){
        @Override public boolean ready(){return true;}
    };
    @BeforeEach void setup(){
        db.execute("CREATE SCHEMA dbo");
        db.execute("CREATE TABLE dbo.Kullanicilar(KullaniciID int,Email varchar(90))");
        db.execute("INSERT INTO dbo.Kullanicilar VALUES(1,'a@example.invalid'),(2,'b@example.invalid')");
        db.execute("CREATE TABLE dbo.Bildirimler(BildirimID bigint,KullaniciID int,Baslik varchar,Detay varchar,Hedef varchar,Zaman timestamp default CURRENT_TIMESTAMP,Okundu bit default 0)");
        db.execute("INSERT INTO dbo.Bildirimler(BildirimID,KullaniciID) VALUES(1,1),(2,1),(3,2)");
    }
    @Test void ownOnly(){
        assertEquals(2,service.inbox().unread());
        service.mark(1);
        assertEquals(1,service.inbox().unread());
        service.mark(0);
        assertEquals(0,service.inbox().unread());
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM dbo.Bildirimler WHERE Okundu=0",Integer.class));
    }
    @Test void foreignDenied(){
        assertThrows(ResponseStatusException.class,()->service.mark(3));
        assertEquals(2,service.inbox().items().size());
    }
}
