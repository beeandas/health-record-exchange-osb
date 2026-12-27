package au.demo.mhr;

import au.demo.mhr.Messages.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

@RestController
public class ConsentController {
    private final JdbcTemplate db;

    public ConsentController(JdbcTemplate db) { this.db = db; }

    /** Allowed only if the patient exists, is not locked, and has not blocked this organisation. */
    @PostMapping(value = "/consent/check", produces = {"application/xml", "text/xml"})
    public ConsentResult check(@RequestBody Request r) {
        Boolean allowed = db.queryForObject("""
            SELECT EXISTS (
              SELECT 1 FROM patient p
              WHERE p.ihi = ? AND NOT p.record_locked
                AND NOT EXISTS (SELECT 1 FROM access_block b WHERE b.ihi = p.ihi AND b.hpio = ?))
            """, Boolean.class, r.ihi(), r.hpio());
        return new ConsentResult(Boolean.TRUE.equals(allowed));
    }
}
