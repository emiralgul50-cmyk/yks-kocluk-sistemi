package com.ykskocluk.task;

import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

public interface Catalog {
    record Topic(int id, int course, String subject, String name) {}
    List<Topic> topics();
    boolean matches(int topic, int course);
}

@Repository
class JdbcCatalog implements Catalog {
    private final JdbcTemplate db;

    JdbcCatalog(JdbcTemplate db) { this.db = db; }

    public List<Topic> topics() {
        return db.query("""
            SELECT k.KonuID,d.DersID,d.SinavTuru+' '+d.DersAdi,k.KonuAdi
            FROM dbo.Konular k JOIN dbo.Dersler d ON d.DersID=k.DersID
            ORDER BY d.SinavTuru,d.DersAdi,k.KonuAdi
            """, (r,i) -> new Topic(r.getInt(1),r.getInt(2),r.getString(3),r.getString(4)));
    }

    public boolean matches(int topic, int course) {
        return db.queryForObject("SELECT COUNT(*) FROM dbo.Konular WITH (HOLDLOCK) WHERE KonuID=? AND DersID=?",
                Integer.class,topic,course)==1;
    }
}
