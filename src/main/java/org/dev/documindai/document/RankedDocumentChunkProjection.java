package org.dev.documindai.document;

import java.util.UUID;

public interface RankedDocumentChunkProjection {

    Long getChunkId();

    UUID getDocumentId();

    String getDocumentTitle();

    String getCategory();

    Integer getChunkIndex();

    String getContent();

    Integer getCharacterCount();

    Double getSimilarityScore();
}

