package database;

import com.mongodb.MongoException;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import exception.StorageException;
import model.Chunk;
import org.bson.Document;

import java.util.ArrayList;
import java.util.List;

/**
 * Provides repository operations for document chunks.
 */
public class ChunkRepository {

    private final MongoCollection<Document> collection;

    public ChunkRepository(MongoDatabase database) {
        this.collection = database.getCollection("chunks");
    }

    public void saveAll(List<Chunk> chunks) {
        if (chunks.isEmpty()) {
            return;
        }

        try {
            List<Document> documents = new ArrayList<>();

            for (Chunk chunk : chunks) {
                Document document = new Document()
                        .append("documentId", chunk.documentId())
                        .append("fileName", chunk.fileName())
                        .append("chunkIndex", chunk.chunkIndex())
                        .append("content", chunk.content())
                        .append("embedding", chunk.embedding());

                documents.add(document);
            }

            collection.insertMany(documents);

        } catch (MongoException e) {
            throw new StorageException("Could not save chunks to MongoDB", e);
        }
    }

    public void deleteByDocumentId(String documentId) {
        try {
            collection.deleteMany(
                    Filters.eq("documentId", documentId)
            );
        } catch (MongoException e) {
            throw new StorageException("Could not delete chunks from MongoDB", e);
        }
    }
}