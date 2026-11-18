package lk.gihanvs.knowledge.document;

import lk.gihanvs.knowledge.document.dto.response.DocumentChunkResponse;
import lk.gihanvs.knowledge.document.dto.response.DocumentResponse;
import lk.gihanvs.knowledge.document.entity.DocumentStatus;
import lk.gihanvs.knowledge.document.entity.DocumentType;
import lk.gihanvs.knowledge.document.service.DocumentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration and lifecycle tests for DocumentService.
 */
@SpringBootTest
class DocumentServiceApplicationTests {

    @Autowired
    private DocumentService documentService;

    @Test
    void contextLoads() {
        assertNotNull(documentService, "DocumentService bean should be loaded into application context");
    }

    @Test
    void testUploadAndChunkingFlow() {
        String content = "Artificial Intelligence (AI) in enterprise knowledge management enables semantic search. "
                + "Retrieval-Augmented Generation (RAG) integrates foundational models with proprietary company data. "
                + "This architecture prevents hallucinations and provides cited answers to complex queries.";

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "enterprise-ai-whitepaper.md",
                "text/markdown",
                content.getBytes(StandardCharsets.UTF_8)
        );

        UUID userId = UUID.randomUUID();
        DocumentResponse response = documentService.uploadDocument(file, "Enterprise AI Whitepaper", userId);

        assertNotNull(response.id(), "Document ID should not be null after upload");
        assertEquals("Enterprise AI Whitepaper", response.title());
        assertEquals(DocumentType.MARKDOWN, response.documentType());
        assertEquals(DocumentStatus.INDEXED, response.status());
        assertTrue(response.chunkCount() > 0, "Document should have at least 1 chunk");

        List<DocumentChunkResponse> chunks = documentService.getDocumentChunks(response.id());
        assertFalse(chunks.isEmpty(), "Chunks list should not be empty");
        assertEquals(0, chunks.getFirst().chunkIndex());

        byte[] downloaded = documentService.downloadDocument(response.id());
        assertArrayEquals(content.getBytes(StandardCharsets.UTF_8), downloaded, "Downloaded content should match original bytes");

        documentService.deleteDocument(response.id());
    }
}
