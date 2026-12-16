package com.ykskocluk.message;

import com.ykskocluk.studyplan.StudentAccess;
import static com.ykskocluk.studyplan.StudentAccess.*;
import java.time.LocalDateTime;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class MessageService {
    public record Message(int id, boolean mine, String body, LocalDateTime sent, boolean seen) {}
    private final JdbcTemplate db;
    private final StudentAccess access;

    public MessageService(JdbcTemplate db, StudentAccess access) {
        this.db = db;
        this.access = access;
    }

    public Map<Integer,Integer> unread(int student) {
        var p = access.get(student);
        Map<Integer,Integer> counts = new HashMap<>();
        db.query("""
            SELECT GonderenID,COUNT(*) FROM dbo.Mesajlar
            WHERE AliciID=? AND OkunduMu=0 GROUP BY GonderenID
            """, r -> { counts.put(r.getInt(1),r.getInt(2)); },p.me());
        return counts;
    }

    public List<Message> history(int student) {
        var p = access.get(student);
        return db.query("""
            SELECT MesajID,GonderenID,MesajIcerigi,GonderimZamani,OkunduMu FROM dbo.Mesajlar
            WHERE (GonderenID=? AND AliciID=?) OR (GonderenID=? AND AliciID=?)
            ORDER BY GonderimZamani,MesajID
            """, (r,i) -> new Message(r.getInt(1),r.getInt(2)==p.me(),r.getString(3),
                r.getTimestamp(4).toLocalDateTime(),r.getBoolean(5)),p.me(),p.peer(),p.peer(),p.me());
    }

    public void send(int student, int recipient, String body) {
        var p = access.get(student);
        if (recipient!=p.peer() || recipient==p.me()) throw denied();
        check(body!=null && body.codePoints().anyMatch(c -> !Character.isWhitespace(c)
                && !Character.isSpaceChar(c) && Character.getType(c)!=Character.FORMAT),
                "Boş mesaj gönderilemez.");
        db.update("INSERT dbo.Mesajlar (GonderenID,AliciID,MesajIcerigi) VALUES (?,?,?)",
                p.me(),p.peer(),body.strip());
    }

    public void read(int student, int last) {
        var p = access.get(student);
        db.update("""
            UPDATE dbo.Mesajlar SET OkunduMu=1
            WHERE AliciID=? AND GonderenID=? AND MesajID<=? AND OkunduMu=0
            """,p.me(),p.peer(),last);
    }
}
