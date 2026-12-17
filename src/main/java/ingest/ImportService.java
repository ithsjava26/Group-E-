package ingest;

import database.DocumentRepository;
import exception.ImportException;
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

    public ImportService(
            FileReaderService fileReaderService,
            ContentHasher contentHasher,
            DocumentRepository documentRepository) {

        this.fileReaderService = fileReaderService;
        this.contentHasher = contentHasher;
        this.documentRepository = documentRepository;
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

            } catch (ImportException e) {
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

            // If the file has changed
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

            return new ImportResult(
                    updatedDocument.fileName(),
                    ImportStatus.UPDATED,
                    "File was updated.",
                    0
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

        // Save the document in MongoDB
        documentRepository.save(newDocument);

        return new ImportResult(
                newDocument.fileName(),
                ImportStatus.IMPORTED,
                "File was imported successfully.",
                0
        );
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

