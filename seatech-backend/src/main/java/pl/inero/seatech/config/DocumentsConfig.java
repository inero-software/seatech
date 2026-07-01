package pl.inero.seatech.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.util.unit.DataSize;

@Getter
@Setter
public class DocumentsConfig {
    private boolean enableDocumentUpload;
    private DataSize maxDocumentSize;
    private DataSize maxTotalDocumentsSize;
    private String[] allowedDocumentExtensions;
}
