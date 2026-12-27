package database;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.ReplaceOptions;
import model.SourceDocument;
import org.bson.Document;
import org.bson.types.ObjectId;

import java.time.Instant;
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

    /**
     * Finds one document by its MongoDB ID, for example the documentId of a search hit.
     */
    public Optional<SourceDocument> findById(String id) {

        if (id == null || !ObjectId.isValid(id)) {
            return Optional.empty();
        }

        Document document = collection.find(
                Filters.eq("_id", new ObjectId(id))
        ).first();

        return Optional.ofNullable(toSourceDocument(document));
    }

    public Optional<SourceDocument> findByFilePath(String filePath) {

        Document document = collection.find(
                Filters.eq("filePath", filePath)
        ).first();

        return Optional.ofNullable(toSourceDocument(document));
    }

    public Optional<SourceDocument> findByContentHash(String contentHash) {

        Document document = collection.find(
                Filters.eq("contentHash", contentHash)
        ).first();

        return Optional.ofNullable(toSourceDocument(document));
    }

    public String save(SourceDocument sourceDocument) {

        Document document = toDocument(sourceDocument);

        collection.insertOne(document);

        return document.getObjectId("_id").toHexString();
    }

    public void update(SourceDocument sourceDocument) {

        if (sourceDocument.id() == null) {
            throw new IllegalArgumentException(
                    "Document ID cannot be null when updating."
            );
        }

        collection.replaceOne(
                Filters.eq("_id", new ObjectId(sourceDocument.id())),
                toDocument(sourceDocument)
        );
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