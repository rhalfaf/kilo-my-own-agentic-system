package pl.softr.editorial.export.api;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pl.softr.editorial.export.ExportService;
import pl.softr.editorial.export.ExportedDraft;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

@RestController
@RequestMapping("/api/article-projects/{articleProjectId}/exports")
public class ExportController {
    private static final MediaType MARKDOWN =
            new MediaType("text", "markdown", StandardCharsets.UTF_8);

    private final ExportService exportService;

    public ExportController(ExportService exportService) {
        this.exportService = exportService;
    }

    @PostMapping
    public ResponseEntity<byte[]> exportApprovedDraft(
            @PathVariable UUID articleProjectId,
            Authentication authentication) {
        ExportedDraft exported = exportService.exportApprovedDraft(
                articleProjectId, authentication.getName());
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(exported.filename(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .contentType(MARKDOWN)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(exported.contentMarkdown().getBytes(StandardCharsets.UTF_8));
    }
}
