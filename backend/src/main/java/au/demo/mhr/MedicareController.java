package au.demo.mhr;

import au.demo.mhr.Messages.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

@RestController
public class MedicareController {
    private final JdbcTemplate db;

    public MedicareController(JdbcTemplate db) { this.db = db; }

    /** Mock Medicare/PBS data held in our own database. */
    @PostMapping(value = "/medicare/summary", produces = {"application/xml", "text/xml"})
    public MedicareSummary summary(@RequestBody Request r) {
        return new MedicareSummary(db.query(
            "SELECT item_date, source, description FROM medicare_summary WHERE ihi = ? ORDER BY item_date DESC",
            (row, i) -> new MedicareItem(row.getString(1), row.getString(2), row.getString(3)),
            r.ihi()));
    }
}
