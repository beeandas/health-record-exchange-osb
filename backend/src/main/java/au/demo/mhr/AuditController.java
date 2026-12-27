package au.demo.mhr;

import au.demo.mhr.Messages.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

@RestController
public class AuditController {
    private final JdbcTemplate db;

    public AuditController(JdbcTemplate db) { this.db = db; }

    @PostMapping(value = "/audit", produces = {"application/xml", "text/xml"})
    public ConsentResult record(@RequestBody AuditRequest a) {
        db.update("INSERT INTO audit_event (operation, ihi, hpio, hpii, outcome) VALUES (?, ?, ?, ?, ?)",
                a.operation(), a.ihi(), a.hpio(), a.hpii(), a.outcome());
        return new ConsentResult(true);
    }
}
