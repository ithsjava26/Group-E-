package database;

import com.mongodb.MongoException;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import exception.StorageException;
import model.SourceDocument;
import org.bson.Document;
import org.bson.types.ObjectId;

import java.util.Date;
import java.util.Optional;

/**
 * Provides repository operations for source document records.
 */
public class DocumentRepository {

    private final MongoCollection<Document> collection;

    public DocumentRepository(MongoDatabase database) {
        this.collection = database.getCollection("documents");
    }

    public Optional<SourceDocument> findByFilePath(String filePath) {

        try {
            Document document = collection.find(
                    Filters.eq("filePath", filePath)
            ).first();

            return Optional.ofNullable(toSourceDocument(document));

        } catch (MongoException e) {
            throw new StorageException("Could not reach MongoDB", e);
        }
    }

    public Optional<SourceDocument> findByContentHash(String contentHash) {

        try {
            Document document = collection.find(
                    Filters.eq("contentHash", contentHash)
            ).first();

            return Optional.ofNullable(toSourceDocument(document));

        } catch (MongoException e) {
            throw new StorageException("Could not reach MongoDB", e);
        }
    }

    public String save(SourceDocument sourceDocument) {

        try {
            Document document = toDocument(sourceDocument);

            collection.insertOne(document);

            return document.getObjectId("_id").toHexString();

        } catch (MongoException e) {
            throw new StorageException("Could not reach MongoDB", e);
        }
    }

    public void update(SourceDocument sourceDocument) {

        if (sourceDocument.id() == null) {
            throw new IllegalArgumentException(
                    "Document ID cannot be null when updating."
            );
        }

        try {
            var result = collection.replaceOne(
                    Filters.eq("_id", new ObjectId(sourceDocument.id())),
                    toDocument(sourceDocument)
            );

            if (result.getMatchedCount() == 0) {
                throw new StorageException(
                        "Document not found in MongoDB."
                );
            }

        } catch (MongoException e) {
            throw new StorageException("Could not reach MongoDB", e);
        }
    }

    private Document toDocument(SourceDocument sourceDocument) {

        return new Document()
                .append("fileName", sourceDocument.fileName())
                .append("filePath", sourceDocument.filePath())
                .append("fileType", sourceDocument.fileType())
                .append("content", sourceDocument.content())
                .append("contentHash", sourceDocument.contentHash())
                .append("createdAt", Date.from(sourceDocument.createdAt()))
                .append("updatedAt", Date.from(sourceDocument.updatedAt()));
    }

    private SourceDocument toSourceDocument(Document document) {

        if (document == null) {
            return null;
        }

        return new SourceDocument(
                document.getObjectId("_id").toHexString(),
                document.getString("fileName"),
                document.getString("filePath"),
                document.getString("fileType"),
                document.getString("content"),
                document.getString("contentHash"),
                document.getDate("createdAt").toInstant(),
                document.getDate("updatedAt").toInstant()
        );
    }
}

