package model;

/**
        * A single search hit: one matching document or chunk.
 *
         * @param fileName   name of the file the hit comes from
 * @param text       the matching text (a snippet for full-text search, the chunk text for vector search)
 * @param score      relevance score (text score or cosine similarity), higher is better
 * @param chunkIndex position of the chunk in its document, or -1 if the hit is not tied to a chunk
 * @param documentId id of the source document
 */
public record SearchHit(String fileName, String text, double score, int chunkIndex, String documentId) {

}

