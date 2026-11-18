package lk.gihanvs.knowledge.document.controller;

import lk.gihanvs.knowledge.document.dto.response.ApiResponse;
import lk.gihanvs.knowledge.document.dto.response.DocumentChunkResponse;
import lk.gihanvs.knowledge.document.dto.response.DocumentResponse;
import lk.gihanvs.knowledge.document.dto.response.PageResponse;
import lk.gihanvs.knowledge.document.service.DocumentService;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

/**
 * REST controller for document ingestion, retrieval, chunk inspection, and download.
 */
@RestController
@RequestMapping("/api/v1/documents")
public class DocumentController {

    private final DocumentService documentService;

    public DocumentController(DocumentService documentService) {
        this.documentService = documentService;
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<DocumentResponse>> uploadDocument(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "title", required = false) String title,
            @RequestHeader(value = "X-User-Id", required = false) UUID uploadedBy
    ) {
        DocumentResponse response = documentService.uploadDocument(file, title, uploadedBy);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Document uploaded and queued for processing", response));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<DocumentResponse>>> getAllDocuments(
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        PageResponse<DocumentResponse> response = documentService.getAllDocuments(pageable);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<DocumentResponse>> getDocumentById(@PathVariable UUID id) {
        DocumentResponse response = documentService.getDocumentById(id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/{id}/chunks")
    public ResponseEntity<ApiResponse<List<DocumentChunkResponse>>> getDocumentChunks(@PathVariable UUID id) {
        List<DocumentChunkResponse> chunks = documentService.getDocumentChunks(id);
        return ResponseEntity.ok(ApiResponse.success(chunks));
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<byte[]> downloadDocument(@PathVariable UUID id) {
        DocumentResponse doc = documentService.getDocumentById(id);
        byte[] data = documentService.downloadDocument(id);

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(doc.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + doc.originalFilename() + "\"")
                .body(data);
    }

    @PostMapping("/{id}/reindex")
    public ResponseEntity<ApiResponse<DocumentResponse>> reindexDocument(@PathVariable UUID id) {
        DocumentResponse response = documentService.processAndChunkDocument(id);
        return ResponseEntity.ok(ApiResponse.success("Document reindexed successfully", response));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteDocument(@PathVariable UUID id) {
        documentService.deleteDocument(id);
        return ResponseEntity.ok(ApiResponse.success("Document deleted successfully", null));
    }
}
