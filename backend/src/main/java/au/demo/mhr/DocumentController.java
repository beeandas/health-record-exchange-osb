package au.demo.mhr;

import au.demo.mhr.Messages.*;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(value = "/documents", produces = {"application/xml", "text/xml"})
public class DocumentController {
    private final JdbcTemplate db;

    public DocumentController(JdbcTemplate db) { this.db = db; }

    @PostMapping("/upload")
    public UploadResult upload(@RequestBody Request r) throws NoSuchAlgorithmException {
        String hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(r.content()));

        // A retry with the same requestId inserts nothing
        int inserted = db.update("""
            INSERT INTO document (request_id, ihi, hpio, hpii, document_type, title, content, sha256)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT (hpio, request_id) DO NOTHING
            """, r.requestId(), r.ihi(), r.hpio(), r.hpii(), r.documentType(), r.title(), r.content(), hash);

        return db.queryForObject(
            "SELECT document_id, ihi, sha256 FROM document WHERE hpio = ? AND request_id = ?",
            (row, i) -> {
                // Same requestId used for a different patient or file is a conflict
                if (!row.getString("ihi").equals(r.ihi()) || !row.getString("sha256").equals(hash)) {
                    return new UploadResult("CONFLICT", null, null);
                }
                return new UploadResult(inserted == 1 ? "STORED" : "ALREADY_STORED",
                        row.getString("document_id"), hash);
            }, r.hpio(), r.requestId());
    }

    @PostMapping("/list")
    public DocumentList list(@RequestBody Request r) {
        return new DocumentList(db.query("""
            SELECT document_id, document_type, title, created_at FROM document
            WHERE ihi = ? ORDER BY created_at DESC
            """,
            (row, i) -> new DocumentInfo(row.getString(1), row.getString(2), row.getString(3),
                    row.getTimestamp(4).toInstant().toString()),
            r.ihi()));
    }

    @PostMapping("/get")
    public DocumentContent get(@RequestBody Request r) {
        // Filtering on ihi too: consent for patient A must not open patient B's document
        return db.query(
            "SELECT title, content, sha256 FROM document WHERE document_id = ? AND ihi = ?",
            (row, i) -> new DocumentContent("FOUND", row.getString(1), row.getBytes(2), row.getString(3)),
            UUID.fromString(r.documentId()), r.ihi())
            .stream().findFirst()
            .orElse(new DocumentContent("NOT_FOUND", null, null, null));
    }
}
