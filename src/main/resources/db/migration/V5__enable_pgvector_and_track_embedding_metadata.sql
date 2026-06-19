CREATE EXTENSION IF NOT EXISTS vector;

ALTER TABLE documents
    ADD COLUMN IF NOT EXISTS indexed_embedding_model VARCHAR(100),
    ADD COLUMN IF NOT EXISTS indexed_embedding_dimensions INTEGER;

UPDATE documents d
SET indexed_embedding_model = dc.embedding_model,
    indexed_embedding_dimensions = CASE
        WHEN dc.embedding_vector IS NULL OR BTRIM(dc.embedding_vector) = '' THEN NULL
        ELSE COALESCE(array_length(string_to_array(dc.embedding_vector, ','), 1), 0)
    END
FROM (
    SELECT DISTINCT ON (document_id)
        document_id,
        embedding_model,
        embedding_vector
    FROM document_chunks
    ORDER BY document_id, chunk_index
) dc
WHERE d.id = dc.document_id
  AND d.status = 'INDEXED'
  AND (d.indexed_embedding_model IS NULL OR d.indexed_embedding_dimensions IS NULL);

