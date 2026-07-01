package pl.inero.seatech.uploads.boundary.controllers;

import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.tuple.Pair;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pl.inero.seatech.uploads.boundary.services.DocumentService;
import pl.inero.seatech.uploads.entity.DocumentMetadata;

import java.util.UUID;

@RestController
@RequestMapping("/documents")
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService documentService;

    @GetMapping("/{bid}")
    public ResponseEntity<Resource> downloadDocument(@PathVariable UUID bid) {
        Pair<DocumentMetadata, Resource> download = documentService.downloadDocument(bid);
        DocumentMetadata metadata = download.getLeft();
        Resource resource = download.getRight();

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + metadata.getOriginalFilename() + "\"")
                .body(resource);
    }
}
