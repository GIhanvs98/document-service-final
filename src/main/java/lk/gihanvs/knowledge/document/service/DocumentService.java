package lk.gihanvs.knowledge.document.service;

import lk.gihanvs.knowledge.document.dto.response.DocumentChunkResponse;
import lk.gihanvs.knowledge.document.dto.response.DocumentResponse;
import lk.gihanvs.knowledge.document.dto.response.PageResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

/**
 * Service contract for document lifecycle operations: upload, retrieval, processing, and chunking.
 */
public interface DocumentService {

    DocumentResponse uploadDocument(MultipartFile file, String title, UUID uploadedBy);

    DocumentResponse getDocumentById(UUID id);

    PageResponse<DocumentResponse> getAllDocuments(Pageable pageable);

    List<DocumentChunkResponse> getDocumentChunks(UUID documentId);

    byte[] downloadDocument(UUID id);

    DocumentResponse processAndChunkDocument(UUID id);

    void deleteDocument(UUID id);
}
