package search;

import com.mongodb.MongoException;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.Projections;
import com.mongodb.client.model.Sorts;
import exception.StorageException;
import model.SearchHit;
import org.bson.Document;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Full text search in the documents collection with a MongoDB text index ($text).
 *
 * - Words: "camelCase variables" finds documents with any of the words, best matches first.
 * - Phrases: put quotes around them, like "\"exact phrase\"".
 * The score is MongoDB's textScore: higher means a better match.
 */
public class FullTextSearchService {

    static final int SNIPPET_LENGTH = 160;

    private final MongoCollection<Document> documents;
    private boolean indexReady;

    public FullTextSearchService(MongoDatabase database) {
        this.documents = database.getCollection("documents");
    }

    public List<SearchHit> search(String query, int topN) {
        List<SearchHit> hits = new ArrayList<>();
        try {
            ensureTextIndex();
            for (Document document : documents.find(Filters.text(query))
                    .projection(Projections.metaTextScore("score"))
                    .sort(Sorts.metaTextScore("score"))
                    .limit(topN)) {
                hits.add(toHit(document, query));
            }
        } catch (MongoException e) {
            throw new StorageException("Full-text search in MongoDB failed: " + e.getMessage(), e);
        }
        return hits;
    }

    /**
     * $text needs a text index. Created on the first search (not at startup), so the app
     * still starts when MongoDB is down. MongoDB does nothing if the index already exists.
     */
    private void ensureTextIndex() {
        if (!indexReady) {
            documents.createIndex(Indexes.text("content"));
            indexReady = true;
        }
    }

    private static SearchHit toHit(Document document, String query) {
        String content = document.getString("content");
        return new SearchHit(
                document.getString("fileName"),
                snippet(content, query),
                document.getDouble("score"),
                -1,                                  // full-text works on whole documents, not chunks
                document.getObjectId("_id").toHexString());
    }

    /**
     * A short piece of the text around the first word of the query that appears in it,
     * so the user sees why the document matched.
     */
    static String snippet(String content, String query) {
        if (content == null || content.isBlank()) {
            return "";
        }
        String text = content.replaceAll("\\s+", " ").strip();
        String lower = text.toLowerCase(Locale.ROOT);

        int match = -1;
        for (String word : query.replace("\"", " ").toLowerCase(Locale.ROOT).split("\\s+")) {
            if (!word.isBlank()) {
                match = lower.indexOf(word);
                if (match >= 0) {
                    break;
                }
            }
        }

        int start = Math.max(0, (match < 0 ? 0 : match) - SNIPPET_LENGTH / 3);
        int end = Math.min(text.length(), start + SNIPPET_LENGTH);
        return (start > 0 ? "..." : "") + text.substring(start, end).strip() + (end < text.length() ? "..." : "");
    }
}