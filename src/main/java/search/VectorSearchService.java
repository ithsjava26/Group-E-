package search;

import com.mongodb.MongoException;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.SearchIndexModel;
import com.mongodb.client.model.SearchIndexType;
import exception.StorageException;
import model.SearchHit;
import org.bson.Document;
import org.bson.conversions.Bson;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * Semantic search in the "chunks" collection with MongoDB's own $vectorSearch.
 *
 * We send the embedding of the question to MongoDB, and the database returns only the best chunks.
 * The stored vectors never leave the database, so this also works with a large number of documents.
 */
public class VectorSearchService {

    static final String INDEX_NAME = "vector_index";

    /** How many close vectors MongoDB looks at before it picks the best ones. More = better but slower. */
    private static final int NUM_CANDIDATES = 100;

    private static final Duration INDEX_TIMEOUT = Duration.ofSeconds(60);
    private static final long POLL_MILLIS = 500;

    private final MongoCollection<Document> chunks;
    private boolean indexReady;

    public VectorSearchService(MongoDatabase database) {
        this.chunks = database.getCollection("chunks");
    }

    /**
     * Returns the {@code topN} chunks whose meaning is closest to the question, best first.
     * The score is between 0 and 1, higher is better.
     */
    public List<SearchHit> search(List<Double> queryVector, int topN) {
        if (queryVector == null || queryVector.isEmpty()) {
            throw new IllegalArgumentException("Query vector must not be empty");
        }
        if (topN < 1 || topN > NUM_CANDIDATES) {
            throw new IllegalArgumentException("topN must be between 1 and " + NUM_CANDIDATES);
        }

        try {
            if (chunks.find().first() == null) {
                return List.of();                    // nothing imported yet, so nothing to index
            }
            ensureVectorIndex(queryVector.size());

            List<SearchHit> hits = new ArrayList<>();
            for (Document chunk : chunks.aggregate(pipeline(queryVector, topN))) {
                hits.add(toHit(chunk));
            }
            return hits;
        } catch (MongoException e) {
            throw new StorageException("Vector search in MongoDB failed: " + e.getMessage(), e);
        }
    }

    /** Step 1 finds the closest chunks, step 2 keeps only the fields we show, plus the score. */
    static List<Bson> pipeline(List<Double> queryVector, int topN) {
        return List.of(
                new Document("$vectorSearch", new Document("index", INDEX_NAME)
                        .append("path", "embedding")
                        .append("queryVector", queryVector)
                        .append("numCandidates", NUM_CANDIDATES)
                        .append("limit", topN)),
                new Document("$project", new Document("documentId", 1)
                        .append("fileName", 1)
                        .append("chunkIndex", 1)
                        .append("content", 1)
                        .append("score", new Document("$meta", "vectorSearchScore"))));
    }

    static SearchHit toHit(Document chunk) {
        return new SearchHit(
                chunk.getString("fileName"),
                chunk.getString("content"),
                chunk.getDouble("score"),
                chunk.getInteger("chunkIndex", 0),
                chunk.getString("documentId"));
    }

    /**
     * $vectorSearch needs a vector index. It is created on the first search and MongoDB builds it
     * in the background, so we wait until it can be used. After that it is kept up to date by MongoDB.
     */
    private void ensureVectorIndex(int dimensions) {
        if (indexReady) {
            return;
        }
        if (findIndex() == null) {
            Document field = new Document("type", "vector")
                    .append("path", "embedding")
                    .append("numDimensions", dimensions)
                    .append("similarity", "cosine");
            chunks.createSearchIndexes(List.of(new SearchIndexModel(
                    INDEX_NAME,
                    new Document("fields", List.of(field)),
                    SearchIndexType.vectorSearch())));
        }
        waitUntilQueryable();
        indexReady = true;
    }

    private void waitUntilQueryable() {
        long deadline = System.nanoTime() + INDEX_TIMEOUT.toNanos();
        while (System.nanoTime() < deadline) {
            Document index = findIndex();
            if (index != null && index.getBoolean("queryable", false)) {
                return;
            }
            try {
                Thread.sleep(POLL_MILLIS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new StorageException("Interrupted while waiting for the vector index", e);
            }
        }
        throw new StorageException("The vector index is not ready yet. Please try again in a moment.");
    }

    private Document findIndex() {
        return chunks.listSearchIndexes().name(INDEX_NAME).first();
    }
}