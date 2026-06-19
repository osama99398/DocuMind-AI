package org.dev.documindai.document;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface KnowledgeDocumentRepository extends JpaRepository<KnowledgeDocument, UUID> {

    boolean existsByChecksumSha256(String checksumSha256);

    Optional<KnowledgeDocument> findByChecksumSha256(String checksumSha256);
}

