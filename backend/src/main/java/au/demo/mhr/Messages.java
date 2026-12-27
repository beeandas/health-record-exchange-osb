package au.demo.mhr;

import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlElementWrapper;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlRootElement;
import java.util.List;

/** The XML shapes exchanged between OSB and this service. */
public final class Messages {
    private Messages() {}

    /** One request shape for all four operations; unused fields stay null. */
    public record Request(String ihi, String hpio, String hpii, String requestId,
                          String documentType, String title, byte[] content, String documentId) {}

    public record AuditRequest(String operation, String ihi, String hpio, String hpii, String outcome) {}

    @JacksonXmlRootElement(localName = "result")
    public record ConsentResult(boolean allowed) {}

    @JacksonXmlRootElement(localName = "result")
    public record UploadResult(String status, String documentId, String sha256) {}

    public record DocumentInfo(String documentId, String documentType, String title, String createdAt) {}

    @JacksonXmlRootElement(localName = "result")
    public record DocumentList(@JacksonXmlElementWrapper(useWrapping = false) List<DocumentInfo> document) {}

    @JacksonXmlRootElement(localName = "result")
    public record DocumentContent(String status, String title, byte[] content, String sha256) {}

    public record MedicareItem(String date, String source, String description) {}

    @JacksonXmlRootElement(localName = "result")
    public record MedicareSummary(@JacksonXmlElementWrapper(useWrapping = false) List<MedicareItem> item) {}
}
