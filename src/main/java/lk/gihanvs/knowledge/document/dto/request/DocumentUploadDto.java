package lk.gihanvs.knowledge.document.dto.request;

import jakarta.validation.constraints.Size;

/**
 * Metadata provided during document upload.
 */
public record DocumentUploadDto(
        @Size(max = 255, message = "Title cannot exceed 255 characters")
        String title
) {
}
