package lk.gihanvs.knowledge.document.dto.response;

import lk.gihanvs.knowledge.document.entity.DocumentChunk;

import java.time.Instant;
import java.util.UUID;

/**
 * Representation of a document chunk payload.
 */
public record DocumentChunkResponse(
        UUID id,
        UUID documentId,
        int chunkIndex,
        String content,
        int tokenCount,
        Instant createdAt
) {
    public static DocumentChunkResponse fromEntity(DocumentChunk chunk) {
        return new DocumentChunkResponse(
                chunk.getId(),
                chunk.getDocument().getId(),
                chunk.getChunkIndex(),
                chunk.getContent(),
                chunk.getTokenCount(),
                chunk.getCreatedAt()
        );
    }
}
