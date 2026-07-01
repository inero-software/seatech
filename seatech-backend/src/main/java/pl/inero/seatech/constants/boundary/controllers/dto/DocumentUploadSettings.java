package pl.inero.seatech.constants.boundary.controllers.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class DocumentUploadSettings {
    private int maxDocumentSizeMb;
    private int maxTotalDocumentsSizeMb;
    private List<String> allowedDocumentExtensions;
}
