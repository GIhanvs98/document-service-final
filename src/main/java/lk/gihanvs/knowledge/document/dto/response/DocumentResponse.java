package lk.gihanvs.knowledge.document.dto.response;

import lk.gihanvs.knowledge.document.entity.Document;
import lk.gihanvs.knowledge.document.entity.DocumentStatus;
import lk.gihanvs.knowledge.document.entity.DocumentType;

import java.time.Instant;
import java.util.UUID;

/**
 * Public document representation returned by API endpoints.
 */
public record DocumentResponse(
        UUID id,
        String title,
        String originalFilename,
        String contentType,
        long fileSize,
        DocumentType documentType,
        DocumentStatus status,
        String errorMessage,
        int chunkCount,
        UUID uploadedBy,
        Instant createdAt,
        Instant updatedAt
) {
    public static DocumentResponse fromEntity(Document doc) {
        return new DocumentResponse(
                doc.getId(),
                doc.getTitle(),
                doc.getOriginalFilename(),
                doc.getContentType(),
                doc.getFileSize(),
                doc.getDocumentType(),
                doc.getStatus(),
                doc.getErrorMessage(),
                doc.getChunkCount(),
                doc.getUploadedBy(),
                doc.getCreatedAt(),
                doc.getUpdatedAt()
        );
    }
}
