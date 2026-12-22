package search;

import org.bson.Document;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Checks the conversion from a MongoDB document to a search candidate. No database needed. */
class ChunkReaderTest {

    @Test
    void copiesAllFields() {
        Document chunk = new Document("documentId", "doc-1")
                .append("fileName", "cats.md")
                .append("chunkIndex", 2)
                .append("content", "Cats sleep a lot.")
                .append("embedding", List.of(0.1, 0.2, 0.3));

        VectorSearchService.Candidate candidate = ChunkReader.toCandidate(chunk);

        assertEquals("cats.md", candidate.fileName());
        assertEquals("Cats sleep a lot.", candidate.text());
        assertEquals(List.of(0.1, 0.2, 0.3), candidate.embedding());
        assertEquals(2, candidate.chunkIndex());
        assertEquals("doc-1", candidate.documentId());
    }

    @Test
    void documentIdCanBeAnObjectId() {
        ObjectId id = new ObjectId();
        Document chunk = new Document("documentId", id).append("embedding", List.of(1.0));

        assertEquals(id.toHexString(), ChunkReader.toCandidate(chunk).documentId());
    }

    @Test
    void missingFileNameAndIndexGetDefaults() {
        Document chunk = new Document("content", "text").append("embedding", List.of(1.0));

        VectorSearchService.Candidate candidate = ChunkReader.toCandidate(chunk);

        assertEquals("(unknown file)", candidate.fileName());
        assertEquals(0, candidate.chunkIndex());
    }
}