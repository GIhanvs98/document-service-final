# AI-Powered Enterprise Knowledge Assistant - Document Service

## Overview
The **Document Service** (`document-service`) is the document ingestion, management, and chunking microservice for the **AI-Powered Enterprise Knowledge Assistant** platform. Built using **Spring Boot 3.x** and **Spring Data JPA**, it provides multi-format file uploads (PDF, TXT, Markdown, DOCX, CSV), local/cloud storage persistence, sliding-window text chunking, and preparation for downstream RAG embedding via the AI Service.

---

## Architectural Decisions & Principles

1. **Decoupled Data Sovereignty**:
   - Manages its own dedicated persistence store (`document_db` PostgreSQL) isolated from the Auth and Vector databases.
2. **Sliding-Window Chunking**:
   - Configurable chunk size (`DOCUMENT_CHUNK_SIZE`) and overlap (`DOCUMENT_CHUNK_OVERLAP`) to preserve semantic coherence across chunk boundaries for downstream RAG vectorization.
3. **Storage Abstraction**:
   - Clean interface-based design (`FileStorageService`) with local filesystem implementation (`LocalFileStorageServiceImpl`) and path traversal security guards, adaptable to S3/GCS.
4. **Clean Layered Architecture**:
   - Thin REST controller (`DocumentController`), service layer (`DocumentService`), centralized exception handling (`CentralizedExceptionHandler`), and immutable records for DTOs.
5. **Observability & Discovery**:
   - Spring Boot Actuator endpoints (`/actuator/health`, `/actuator/info`).
   - Dynamic registration with **Netflix Eureka Discovery Server** on port `8761`.

---

## REST API Specification

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/api/v1/documents/upload` | Multipart file upload with metadata |
| `GET` | `/api/v1/documents` | Paginated listing of documents |
| `GET` | `/api/v1/documents/{id}` | Retrieve document details by UUID |
| `GET` | `/api/v1/documents/{id}/chunks` | Retrieve chunked text segments for document |
| `GET` | `/api/v1/documents/{id}/download` | Download raw original file bytes |
| `POST` | `/api/v1/documents/{id}/reindex` | Trigger re-chunking and status update |
| `DELETE`| `/api/v1/documents/{id}` | Delete document and stored filesystem files |

---

## Environment Variables & `.env` Reference

Copy `.env.example` to create your local `.env`:
```bash
cp .env.example .env
```

| Variable | Description | Default Value |
|---|---|---|
| `SERVER_PORT` | HTTP port for Document Service | `8082` |
| `SPRING_APPLICATION_NAME` | Service discovery application name | `document-service` |
| `DB_HOST` | PostgreSQL host | `localhost` |
| `DB_PORT` | PostgreSQL port | `5432` |
| `DB_NAME` | PostgreSQL database name | `document_db` |
| `DB_USERNAME` | PostgreSQL username | `postgres` |
| `DB_PASSWORD` | PostgreSQL password | `postgres` |
| `STORAGE_LOCATION` | Local file uploads directory | `uploads` |
| `DOCUMENT_CHUNK_SIZE` | Target character length per chunk | `500` |
| `DOCUMENT_CHUNK_OVERLAP` | Overlap character count across chunks | `50` |
| `AI_SERVICE_URL` | AI Service endpoint for embedding dispatch | `http://localhost:8083` |
| `EUREKA_SERVICE_URL` | Eureka discovery registry URL | `http://localhost:8761/eureka/` |

---

## Project Structure

```text
document-service/
├── .env                  # Local environment configurations (git-ignored)
├── .env.example          # Environment template
├── .gitignore            # Git exclusion rules
├── pom.xml               # Maven POM with Spring Boot, Data JPA & Validation
├── README.md             # Document service documentation
└── src/
    ├── main/
    │   ├── java/lk/gihanvs/knowledge/document/
    │   │   ├── DocumentServiceApplication.java
    │   │   ├── controller/
    │   │   │   └── DocumentController.java
    │   │   ├── dto/
    │   │   │   ├── request/
    │   │   │   │   └── DocumentUploadDto.java
    │   │   │   └── response/
    │   │   │       ├── ApiResponse.java
    │   │   │       ├── DocumentChunkResponse.java
    │   │   │       ├── DocumentResponse.java
    │   │   │       └── PageResponse.java
    │   │   ├── entity/
    │   │   │   ├── Document.java
    │   │   │   ├── DocumentChunk.java
    │   │   │   ├── DocumentStatus.java
    │   │   │   └── DocumentType.java
    │   │   ├── exception/
    │   │   │   ├── CentralizedExceptionHandler.java
    │   │   │   ├── DocumentNotFoundException.java
    │   │   │   ├── ErrorResponse.java
    │   │   │   ├── InvalidFileException.java
    │   │   │   └── StorageException.java
    │   │   ├── repository/
    │   │   │   ├── DocumentChunkRepository.java
    │   │   │   └── DocumentRepository.java
    │   │   └── service/
    │   │       ├── DocumentService.java
    │   │       ├── FileStorageService.java
    │   │       └── impl/
    │   │           ├── DocumentServiceImpl.java
    │   │           └── LocalFileStorageServiceImpl.java
    │   └── resources/
    │       └── application.yml
    └── test/
        ├── java/lk/gihanvs/knowledge/document/
        │   └── DocumentServiceApplicationTests.java
        └── resources/
            └── application.yml
```

---

## Setup & Running Instructions

### Prerequisites
- **JDK 21** installed and configured (`JAVA_HOME` pointing to Java 21)
- **Apache Maven 3.8+** installed
- **PostgreSQL 14+** running with `document_db` created
- **Eureka Discovery Server** running on port `8761`

### 1. Build the Service
```bash
cd /home/gihanvs/projects/final/document-service
mvn clean package
```

### 2. Run the Service
```bash
mvn spring-boot:run
```

Or run the packaged executable JAR:
```bash
java -jar target/document-service-0.0.1-SNAPSHOT.jar
```

### 3. Verify Health & APIs
```bash
# Health check
curl http://localhost:8082/actuator/health

# Upload a document
curl -X POST http://localhost:8082/api/v1/documents/upload \
  -F "file=@sample.txt" \
  -F "title=Sample Document"
```
