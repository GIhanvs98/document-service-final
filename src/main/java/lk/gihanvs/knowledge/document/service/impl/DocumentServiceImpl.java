package lk.gihanvs.knowledge.document.service.impl;

import lk.gihanvs.knowledge.document.dto.response.DocumentChunkResponse;
import lk.gihanvs.knowledge.document.dto.response.DocumentResponse;
import lk.gihanvs.knowledge.document.dto.response.PageResponse;
import lk.gihanvs.knowledge.document.entity.Document;
import lk.gihanvs.knowledge.document.entity.DocumentChunk;
import lk.gihanvs.knowledge.document.entity.DocumentType;
import lk.gihanvs.knowledge.document.exception.DocumentNotFoundException;
import lk.gihanvs.knowledge.document.exception.InvalidFileException;
import lk.gihanvs.knowledge.document.repository.DocumentChunkRepository;
import lk.gihanvs.knowledge.document.repository.DocumentRepository;
import lk.gihanvs.knowledge.document.service.DocumentService;
import lk.gihanvs.knowledge.document.service.FileStorageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Implementation of DocumentService managing document ingestion, persistence,
 * filesystem storage, and sliding-window text chunking.
 */
@Service
@Transactional
public class DocumentServiceImpl implements DocumentService {

    private static final Logger log = LoggerFactory.getLogger(DocumentServiceImpl.class);

    private final DocumentRepository documentRepository;
    private final DocumentChunkRepository chunkRepository;
    private final FileStorageService fileStorageService;
    private final int chunkSize;
    private final int chunkOverlap;

    public DocumentServiceImpl(
            DocumentRepository documentRepository,
            DocumentChunkRepository chunkRepository,
            FileStorageService fileStorageService,
            @Value("${app.chunking.size:500}") int chunkSize,
            @Value("${app.chunking.overlap:50}") int chunkOverlap
    ) {
        this.documentRepository = documentRepository;
        this.chunkRepository = chunkRepository;
        this.fileStorageService = fileStorageService;
        this.chunkSize = chunkSize;
        this.chunkOverlap = chunkOverlap;
    }

    @Override
    public DocumentResponse uploadDocument(MultipartFile file, String title, UUID uploadedBy) {
        if (file == null || file.isEmpty()) {
            throw new InvalidFileException("Cannot upload an empty file");
        }

        String originalFilename = file.getOriginalFilename() != null ? file.getOriginalFilename() : "document.txt";
        String cleanTitle = (title != null && !title.isBlank()) ? title : originalFilename;
        DocumentType documentType = detectDocumentType(originalFilename);

        String storedFilename = UUID.randomUUID() + "_" + originalFilename.replaceAll("[^a-zA-Z0-9._-]", "_");
        fileStorageService.store(file, storedFilename);

        Document document = new Document(
                cleanTitle,
                originalFilename,
                storedFilename,
                file.getContentType() != null ? file.getContentType() : "application/octet-stream",
                file.getSize(),
                documentType,
                uploadedBy
        );

        Document saved = documentRepository.save(document);
        log.info("Document saved with ID: {}, type: {}", saved.getId(), saved.getDocumentType());

        // Process text-based documents immediately
        if (isTextExtractable(documentType)) {
            return processAndChunkDocument(saved.getId());
        }

        return DocumentResponse.fromEntity(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public DocumentResponse getDocumentById(UUID id) {
        Document document = documentRepository.findById(id)
                .orElseThrow(() -> new DocumentNotFoundException("Document not found with ID: " + id));
        return DocumentResponse.fromEntity(document);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<DocumentResponse> getAllDocuments(Pageable pageable) {
        return PageResponse.of(documentRepository.findAll(pageable), DocumentResponse::fromEntity);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DocumentChunkResponse> getDocumentChunks(UUID documentId) {
        if (!documentRepository.existsById(documentId)) {
            throw new DocumentNotFoundException("Document not found with ID: " + documentId);
        }
        return chunkRepository.findAllByDocumentIdOrderByChunkIndexAsc(documentId).stream()
                .map(DocumentChunkResponse::fromEntity)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] downloadDocument(UUID id) {
        Document document = documentRepository.findById(id)
                .orElseThrow(() -> new DocumentNotFoundException("Document not found with ID: " + id));
        return fileStorageService.readBytes(document.getStoredFilename());
    }

    @Override
    public DocumentResponse processAndChunkDocument(UUID id) {
        Document document = documentRepository.findById(id)
                .orElseThrow(() -> new DocumentNotFoundException("Document not found with ID: " + id));

        try {
            document.markProcessing();
            documentRepository.saveAndFlush(document);

            byte[] fileBytes = fileStorageService.readBytes(document.getStoredFilename());
            String rawText;

            if (document.getDocumentType() == DocumentType.PDF) {
                try (PDDocument pdDocument = Loader.loadPDF(fileBytes)) {
                    PDFTextStripper stripper = new PDFTextStripper();
                    rawText = stripper.getText(pdDocument);
                }
            } else if (document.getDocumentType() == DocumentType.DOCX) {
                rawText = extractDocxText(fileBytes);
            } else {
                rawText = new String(fileBytes, StandardCharsets.UTF_8);
            }

            if (rawText == null || rawText.isBlank()) {
                log.warn("Extracted empty text from document {}", id);
                document.markIndexed(0);
                return DocumentResponse.fromEntity(documentRepository.save(document));
            }

            List<String> textChunks = splitTextIntoChunks(rawText, chunkSize, chunkOverlap);

            chunkRepository.deleteAllByDocumentId(document.getId());

            List<DocumentChunk> chunks = new ArrayList<>();
            for (int i = 0; i < textChunks.size(); i++) {
                String chunkText = textChunks.get(i);
                int tokenEstimate = (int) Math.ceil(chunkText.length() / 4.0);
                chunks.add(new DocumentChunk(document, i, chunkText, tokenEstimate));
            }

            chunkRepository.saveAll(chunks);
            document.markIndexed(chunks.size());
            Document updated = documentRepository.save(document);

            log.info("Document {} indexed successfully with {} chunks", id, chunks.size());
            return DocumentResponse.fromEntity(updated);
        } catch (Exception e) {
            log.error("Failed to process document {}: {}", id, e.getMessage(), e);
            document.markFailed(e.getMessage());
            Document failed = documentRepository.save(document);
            return DocumentResponse.fromEntity(failed);
        }
    }

    @Override
    public void deleteDocument(UUID id) {
        Document document = documentRepository.findById(id)
                .orElseThrow(() -> new DocumentNotFoundException("Document not found with ID: " + id));

        fileStorageService.delete(document.getStoredFilename());
        documentRepository.delete(document);
        log.info("Deleted document and associated chunks: {}", id);
    }

    private DocumentType detectDocumentType(String filename) {
        String lower = filename.toLowerCase();
        if (lower.endsWith(".pdf")) return DocumentType.PDF;
        if (lower.endsWith(".txt")) return DocumentType.TXT;
        if (lower.endsWith(".md") || lower.endsWith(".markdown")) return DocumentType.MARKDOWN;
        if (lower.endsWith(".docx")) return DocumentType.DOCX;
        if (lower.endsWith(".csv")) return DocumentType.CSV;
        return DocumentType.OTHER;
    }

    private boolean isTextExtractable(DocumentType type) {
        return type == DocumentType.TXT || type == DocumentType.MARKDOWN || type == DocumentType.CSV
                || type == DocumentType.PDF || type == DocumentType.DOCX;
    }

    private String extractDocxText(byte[] fileBytes) throws Exception {
        try (java.util.zip.ZipInputStream zis = new java.util.zip.ZipInputStream(new java.io.ByteArrayInputStream(fileBytes))) {
            java.util.zip.ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                if ("word/document.xml".equals(entry.getName())) {
                    javax.xml.parsers.DocumentBuilderFactory factory = javax.xml.parsers.DocumentBuilderFactory.newInstance();
                    factory.setNamespaceAware(true);
                    org.w3c.dom.Document xmlDoc = factory.newDocumentBuilder().parse(zis);
                    org.w3c.dom.NodeList textNodes = xmlDoc.getElementsByTagNameNS("*", "t");
                    StringBuilder sb = new StringBuilder();
                    for (int i = 0; i < textNodes.getLength(); i++) {
                        sb.append(textNodes.item(i).getTextContent()).append(" ");
                    }
                    return sb.toString().trim();
                }
            }
        }
        return "";
    }

    private List<String> splitTextIntoChunks(String text, int size, int overlap) {
        List<String> chunks = new ArrayList<>();
        if (text == null || text.isBlank()) {
            return chunks;
        }

        String cleaned = text.trim();
        int length = cleaned.length();

        if (length <= size) {
            chunks.add(cleaned);
            return chunks;
        }

        int step = Math.max(1, size - overlap);
        for (int start = 0; start < length; start += step) {
            int end = Math.min(start + size, length);
            chunks.add(cleaned.substring(start, end));
            if (end >= length) {
                break;
            }
        }
        return chunks;
    }
}
