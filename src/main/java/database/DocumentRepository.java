package database;

import model.SourceDocument;

import java.util.Optional;

/**
 * Provides repository operations for source document records.
 * Supports lookup by file path and content hash, generation of document
 * identifiers, and persistence of newly created or modified source documents.
 */
public class DocumentRepository {
        public Optional<SourceDocument> findByFilePath(String filePath) {
            return Optional.empty();
        }

        public Optional<SourceDocument> findByContentHash(String contentHash) {
            return Optional.empty();
        }

        public int getNextDocumentId() {
            return 0;
        }

        public void save(SourceDocument document) {

        }

        public void update(SourceDocument document) {

        }
    }