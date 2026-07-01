package pl.inero.seatech.uploads.boundary.mappers;

import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;
import pl.inero.seatech.commons.UniformDTOEntityMapper;
import pl.inero.seatech.commons.utils.DateUtils;
import pl.inero.seatech.noa.entity.Noa;
import pl.inero.seatech.uploads.boundary.controllers.dto.DocumentDTO;
import pl.inero.seatech.uploads.entity.DocumentMetadata;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class DocumentMetadataMapper extends UniformDTOEntityMapper<DocumentMetadata, DocumentDTO, DocumentMetadataMapper.Context> {
    public record Context(String timeZone, MultipartFile file, Noa noa, String uploader, LocalDateTime uploadAt) {}

    @Override
    public DocumentDTO mapToDTO(DocumentMetadata metadata, Context context) {
        if (metadata == null) {
            return null;
        }

        return DocumentDTO.builder()
                .bid(metadata.getBid())
                .uploadAt(DateUtils.localToZoned(metadata.getUploadAt(), context.timeZone))
                .uploader(metadata.getUploader())
                .description(metadata.getDescription())
                .originalFilename(metadata.getOriginalFilename())
                .size(metadata.getSize())
                .build();
    }

    @Override
    public DocumentMetadata mapToEntity(DocumentDTO dto, Context context) {
        DocumentMetadata metadata = new DocumentMetadata();
        metadata.setDescription(dto.getDescription());
        metadata.setOriginalFilename(context.file.getOriginalFilename());
        metadata.setNoa(context.noa);
        metadata.setUploader(context.uploader);
        metadata.setUploadAt(context.uploadAt);
        metadata.setSize(context.file.getSize());
        metadata.setBucketKey("uploads/" + context.noa.getBid() + "/" + metadata.getBid());

        return metadata;
    }
}
