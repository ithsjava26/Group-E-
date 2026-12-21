package ingest;

import database.ChunkRepository;
import database.DocumentRepository;
import embedding.OllamaEmbeddingClient;
import exception.DocSearchException;
import exception.ImportException;
import model.Chunk;
import model.ImportResult;
import model.ImportStatus;
import model.SourceDocument;

import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Imports UTF-8 text and Markdown files, reporting each file's result.
 */
public class ImportService {

    private final FileReaderService fileReaderService;
    private final ContentHasher contentHasher;
    private final DocumentRepository documentRepository;
    private final ChunkRepository chunkRepository;
    private final OllamaEmbeddingClient embeddingClient;
    private final int chunkSize;
    private final int chunkOverlap;

    public ImportService(
            FileReaderService fileReaderService,
            ContentHasher contentHasher,
            DocumentRepository documentRepository,
            ChunkRepository chunkRepository,
            OllamaEmbeddingClient embeddingClient,
            int chunkSize,
            int chunkOverlap) {

        this.fileReaderService = fileReaderService;
        this.contentHasher = contentHasher;
        this.documentRepository = documentRepository;
        this.chunkRepository = chunkRepository;
        this.embeddingClient = embeddingClient;
        this.chunkSize = chunkSize;
        this.chunkOverlap = chunkOverlap;
    }

    public List<ImportResult> importPath(Path path) {

        List<Path> files = fileReaderService.findFiles(path);
        List<ImportResult> results = new ArrayList<>();

        for (Path file : files) {

            if (!fileReaderService.isSupportedFile(file)) {
                results.add(new ImportResult(
                        file.getFileName().toString(),
                        ImportStatus.SKIPPED,
                        "Unsupported file format.",
                        0
                ));
                continue;
            }

            try {
                results.add(importFile(file));

            } catch (DocSearchException e) {
                results.add(new ImportResult(
                        file.getFileName().toString(),
                        ImportStatus.FAILED,
                        e.getMessage(),
                        0
                ));
            }
        }

        return results;
    }

    private ImportResult importFile(Path file) {

        // Read the file contents
        String content = fileReaderService.readContent(file);

        // Calculate a hash of the contents
        String hash = contentHasher.calculateHash(content);

        // Get the file's absolute path
        String filePath = file.toAbsolutePath()
                .normalize()
                .toString();

        // Check whether the file already exists
        Optional<SourceDocument> existingDocument =
                documentRepository.findByFilePath(filePath);

        if (existingDocument.isPresent()) {

            SourceDocument existing = existingDocument.get();

            // If the contents are unchanged
            if (existing.contentHash().equals(hash)) {
                return new ImportResult(
                        existing.fileName(),
                        ImportStatus.SKIPPED,
                        "File has not changed.",
                        0
                );
            }

            // If the file has changed, prepare new chunks first
            List<Chunk> newChunks = createChunks(
                    content,
                    existing.id(),
                    file.getFileName().toString()
            );

            SourceDocument updatedDocument = new SourceDocument(
                    existing.id(),
                    file.getFileName().toString(),
                    filePath,
                    getFileType(file),
                    content,
                    hash,
                    existing.createdAt(),
                    Instant.now()
            );

            documentRepository.update(updatedDocument);

            // Replace the old chunks with the new chunks
            chunkRepository.deleteByDocumentId(existing.id());
            chunkRepository.saveAll(newChunks);

            return new ImportResult(
                    updatedDocument.fileName(),
                    ImportStatus.UPDATED,
                    "File was updated.",
                    newChunks.size()
            );
        }

        // Check whether the same content already exists
        Optional<SourceDocument> duplicate =
                documentRepository.findByContentHash(hash);

        if (duplicate.isPresent()) {
            return new ImportResult(
                    file.getFileName().toString(),
                    ImportStatus.DUPLICATE,
                    "The same content already exists in another file.",
                    0
            );
        }

        // Create a new document
        Instant now = Instant.now();

        SourceDocument newDocument = new SourceDocument(
                null,
                file.getFileName().toString(),
                filePath,
                getFileType(file),
                content,
                hash,
                now,
                now
        );

        // Save the document and retrieve its MongoDB ID
        String documentId = documentRepository.save(newDocument);

        // Create chunks and embeddings
        List<Chunk> chunks = createChunks(
                content,
                documentId,
                newDocument.fileName()
        );

        // Save chunks in MongoDB
        chunkRepository.saveAll(chunks);

        return new ImportResult(
                newDocument.fileName(),
                ImportStatus.IMPORTED,
                "File was imported successfully.",
                chunks.size()
        );
    }

    // Splits the document into chunks, creates embeddingsand returns the chunks ready to be saved in MongoDB.
    private List<Chunk> createChunks(
            String content,
            String documentId,
            String fileName) {

        List<String> textChunks = Chunker.chunk(
                content,
                chunkSize,
                chunkOverlap
        );

        List<Chunk> chunks = new ArrayList<>();

        for (int i = 0; i < textChunks.size(); i++) {

            String chunkText = textChunks.get(i);

            List<Double> embedding = embeddingClient.embed(chunkText);

            Chunk chunk = new Chunk(
                    null,
                    documentId,
                    fileName,
                    i,
                    chunkText,
                    embedding
            );

            chunks.add(chunk);
        }

        return chunks;
    }

    private String getFileType(Path file) {

        String fileName = file.getFileName()
                .toString()
                .toLowerCase(Locale.ROOT);

        if (fileName.endsWith(".txt")) {
            return "txt";
        }

        if (fileName.endsWith(".md")) {
            return "md";
        }

        throw new ImportException(
                "Unsupported file format: " + file
        );
    }
}


