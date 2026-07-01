package pl.inero.seatech.uploads.boundary.services;

import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.java.Log;
import org.apache.commons.io.FilenameUtils;
import org.apache.commons.lang3.tuple.Pair;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import pl.inero.commons.auth.boundary.AuthContext;
import pl.inero.seatech.config.FeaturesConfig;
import pl.inero.seatech.uploads.boundary.controllers.dto.DocumentDTO;
import pl.inero.seatech.uploads.boundary.mappers.DocumentMetadataMapper;
import pl.inero.seatech.uploads.control.repositories.DocumentMetadataRepository;
import pl.inero.seatech.uploads.entity.DocumentMetadata;
import pl.inero.seatech.noa.entity.Noa;

import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.*;

@Service
@Log
@RequiredArgsConstructor
public class DocumentService {
    private final FileStorageService fileStorageService;
    private final AuthContext authContext;
    private final DocumentMetadataRepository documentMetadataRepository;
    private final FeaturesConfig featuresConfig;
    private final DocumentMetadataMapper documentMetadataMapper;

    private void validateDtos(List<DocumentDTO> dtos) {
        // DTOs must either reference existing documents (bid) or new multipart files (multipartFileIndex)
        for (DocumentDTO dto : dtos) {
            if (dto.getBid() == null && dto.getMultipartFileIndex() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "document.invalid.dto");
            }
            if (dto.getBid() != null && dto.getMultipartFileIndex() != null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "document.invalid.dto");
            }
        }
    }

    private void validateMultipartReferences(List<DocumentDTO> dtos, int multipartFileCount) {
        // All multipart files must be referenced by dtos exactly once
        int[] refCounts = new int[multipartFileCount];

        for (DocumentDTO dto : dtos) {
            if (dto.getBid() == null && dto.getMultipartFileIndex() != null) {
                int index = dto.getMultipartFileIndex();
                if (index < 0 || index >= multipartFileCount) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "document.invalid.reference");
                }
                refCounts[index] += 1;
            }
        }

        for (int refCount : refCounts) {
            if (refCount != 1) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "document.invalid.references");
            }
        }
    }

    private void validateMaxTotalSize(List<DocumentDTO> dtos, List<MultipartFile> files) {
        List<UUID> existingDocumentBids = dtos.stream()
                .map(DocumentDTO::getBid)
                .filter(Objects::nonNull)
                .toList();

        List<DocumentMetadata> existingDocuments = documentMetadataRepository.findAllByBidIn(existingDocumentBids);

        long existingDocumentsTotalSize = existingDocuments.stream()
                .mapToLong(DocumentMetadata::getSize)
                .sum();

        long newDocumentsTotalSize = files.stream()
                .mapToLong(MultipartFile::getSize)
                .sum();

        long maxAllowedSizeBytes = featuresConfig.getDocuments().getMaxTotalDocumentsSize().toBytes();
        if (existingDocumentsTotalSize + newDocumentsTotalSize > maxAllowedSizeBytes) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "document.invalid.total-size");
        }
    }

    private void validateMaxDocumentSize(List<MultipartFile> files) {
        long maxAllowedSizeBytes = featuresConfig.getDocuments().getMaxDocumentSize().toBytes();
        for (MultipartFile file : files) {
            if (file.getSize() > maxAllowedSizeBytes) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "document.invalid.size");
            }
        }
    }

    private void validateExtensions(List<DocumentDTO> dtos) {
        List<String> allowed = Arrays.asList(featuresConfig.getDocuments().getAllowedDocumentExtensions());

        boolean anyInvalid = dtos.stream()
                .map(DocumentDTO::getOriginalFilename)
                .filter(Objects::nonNull)
                .map(filename -> FilenameUtils.getExtension(filename).toLowerCase())
                .anyMatch(ext -> !allowed.contains(ext));

        if (anyInvalid) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "document.invalid.extension");
        }
    }

    public void validateDocumentDTOs(List<DocumentDTO> dtos, List<MultipartFile> files) {
        if (dtos == null) {
            dtos = new ArrayList<>();
        }
        if (files == null) {
            files = new ArrayList<>();
        }
        int multipartFileCount = files.size();

        validateDtos(dtos);
        validateMultipartReferences(dtos, multipartFileCount);
        validateMaxTotalSize(dtos, files);
        validateMaxDocumentSize(files);
        validateExtensions(dtos);
    }

    public void updateDocuments(@NotNull Noa noa, List<DocumentDTO> dtos, List<MultipartFile> multipartFiles) {
        if (dtos == null) {
            dtos = new ArrayList<>();
        }

        if (noa.getDocuments() == null) {
            noa.setDocuments(new ArrayList<>());
        }

        List<DocumentDTO> newUploads = dtos.stream()
                .filter(dto -> dto.getMultipartFileIndex() != null)
                .sorted(Comparator.comparing(DocumentDTO::getMultipartFileIndex))
                .toList();

        List<DocumentDTO> existingDocuments = dtos.stream()
                .filter(dto -> dto.getBid() != null)
                .toList();

        // Delete existing documents not referenced by dtos
        List<UUID> existingDocumentsBidsToKeep = existingDocuments.stream()
                .map(DocumentDTO::getBid)
                .toList();

        List<DocumentMetadata> documentsToDelete = noa.getDocuments().stream()
                .filter(doc -> !existingDocumentsBidsToKeep.contains(doc.getBid()))
                .toList();

        for (DocumentMetadata docToDelete : documentsToDelete) {
            deleteDocument(docToDelete.getBid(), noa);
        }

        // Update descriptions of existing documents
        for (DocumentDTO existingDto : existingDocuments) {
            updateDocument(existingDto.getBid(), existingDto.getDescription(), noa.getDocuments());
        }

        // Create new documents
        for (DocumentDTO newUpload : newUploads) {
            MultipartFile multipartFile = multipartFiles.get(newUpload.getMultipartFileIndex());
            createDocument(noa, newUpload, multipartFile);
        }
    }

    private void createDocument(Noa noa, DocumentDTO documentDTO, MultipartFile multipartFile) {
        DocumentMetadata metadata = documentMetadataMapper.mapToEntity(documentDTO, new DocumentMetadataMapper.Context(
                null,
                multipartFile,
                noa,
                authContext.getJwtClaim("given_name") + " " + authContext.getJwtClaim("family_name"),
                LocalDateTime.now()
        ));

        String key = metadata.getBucketKey();

        try {
            fileStorageService.uploadFile(key, multipartFile.getInputStream(), multipartFile.getSize());
        } catch (Exception e) {
            log.severe("Failed to upload file (" + key + ") to S3: " + e.getMessage());
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "s3.failed.upload", e);
        }

        noa.getDocuments().add(metadata);
    }

    private void updateDocument(UUID documentBid, String description, List<DocumentMetadata> documents) {
        DocumentMetadata metadata = documents.stream()
                .filter(doc -> doc.getBid().equals(documentBid))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "document.not.found"));

        metadata.setDescription(description);
    }

    private void deleteDocument(UUID documentBid, Noa noa) {
        DocumentMetadata metadata = noa.getDocuments().stream()
                .filter(doc -> doc.getBid().equals(documentBid))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "document.not.found"));

        try {
            fileStorageService.deleteFile(metadata.getBucketKey());
        } catch (Exception e) {
            log.severe("Failed to delete file (" + metadata.getBucketKey() + ") from S3: " + e.getMessage());
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "s3.failed.delete", e);
        }

        noa.getDocuments().remove(metadata);
    }

    public Pair<DocumentMetadata, Resource> downloadDocument(UUID documentBid) {
        DocumentMetadata metadata = documentMetadataRepository.findByBid(documentBid)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "document.not.found"));

        Resource resource;
        try {
            InputStream inputStream = fileStorageService.downloadFile(metadata.getBucketKey());
            resource = new InputStreamResource(inputStream);
        } catch (Exception e) {
            log.severe("Failed to download file (" + metadata.getBucketKey() + ") from S3: " + e.getMessage());
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "s3.failed.download", e);
        }

        return Pair.of(metadata, resource);
    }

    /**
     * Warning: Only deletes objects from S3. Metadata in the database must be deleted separately.
     */
    public void deleteAllDocumentsForNoa(Noa noa) {
        fileStorageService.deleteDirectory("uploads/" + noa.getBid() + "/");
    }

    /**
     * Warning: Only deletes objects from S3. Metadata in the database must be deleted separately.
     */
    public void deleteAllStoredDocuments() {
        fileStorageService.deleteDirectory("uploads/");
    }
}
