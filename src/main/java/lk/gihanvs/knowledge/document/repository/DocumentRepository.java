package lk.gihanvs.knowledge.document.repository;

import lk.gihanvs.knowledge.document.entity.Document;
import lk.gihanvs.knowledge.document.entity.DocumentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

/**
 * Data access repository for Document aggregates.
 */
@Repository
public interface DocumentRepository extends JpaRepository<Document, UUID> {

    Page<Document> findAllByStatus(DocumentStatus status, Pageable pageable);

    Page<Document> findAllByUploadedBy(UUID uploadedBy, Pageable pageable);

    List<Document> findAllByStatus(DocumentStatus status);

    long countByStatus(DocumentStatus status);
}
