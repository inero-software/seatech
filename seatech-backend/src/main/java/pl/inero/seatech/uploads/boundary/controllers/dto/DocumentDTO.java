package pl.inero.seatech.uploads.boundary.controllers.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Data;

import java.time.ZonedDateTime;
import java.util.UUID;

/**
 * Data Transfer Object for DocumentMetadata. When sent from backend to frontend, multipartFileIndex is always null and
 * the rest of fields are filled with data from the database. When sent from frontend to backend, either
 * multipartFileIndex is not null or bid field is not null, depending on whether the document is newly uploaded
 * or already existing in the database.
 */
@Data
@Builder
public class DocumentDTO {
    private UUID bid;
    private ZonedDateTime uploadAt;
    private Integer multipartFileIndex;
    private String uploader;
    private String description;
    @NotNull
    private String originalFilename;
    private long size;
}
