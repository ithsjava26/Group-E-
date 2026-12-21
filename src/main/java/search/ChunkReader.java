package search;

import com.mongodb.MongoException;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import exception.StorageException;
import org.bson.Document;

import java.util.ArrayList;
import java.util.List;

/**
 * Reads the chunks and their embedding vectors from the MongoDB collection "chunks",
 * so VectorSearchService can compare them with the question.
 *
 * Read side only: the import writes the chunks. Expected fields per chunk:
 * documentId, fileName, chunkIndex, content, embedding (list of numbers).
 */
public class ChunkReader {

    private final MongoCollection<Document> chunks;

    public ChunkReader(MongoDatabase database) {
        this.chunks = database.getCollection("chunks");
    }

    /** Every chunk that has an embedding. Chunks without one are skipped. */
    public List<VectorSearchService.Candidate> findAllWithEmbeddings() {
        List<VectorSearchService.Candidate> candidates = new ArrayList<>();
        try {
            for (Document chunk : chunks.find(Filters.exists("embedding"))) {
                candidates.add(toCandidate(chunk));
            }
        } catch (MongoException e) {
            throw new StorageException("Could not read chunks from MongoDB: " + e.getMessage(), e);
        }
        return candidates;
    }

    static VectorSearchService.Candidate toCandidate(Document chunk) {
        String fileName = chunk.getString("fileName");
        Object documentId = chunk.get("documentId");     // works for both String and ObjectId
        return new VectorSearchService.Candidate(
                fileName == null ? "(unknown file)" : fileName,
                chunk.getString("content"),
                chunk.getList("embedding", Double.class),
                chunk.getInteger("chunkIndex", 0),
                documentId == null ? "" : documentId.toString());
    }
}