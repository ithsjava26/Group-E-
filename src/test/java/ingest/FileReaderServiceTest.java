package ingest;

import exception.ImportException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FileReaderServiceTest {

    @TempDir
    Path tempDir;

    private final FileReaderService fileReaderService =
            new FileReaderService();

    @Test
    void missingPathShouldThrowImportException() {

        Path missingPath = tempDir.resolve("missing.txt");

        assertThrows(
                ImportException.class,
                () -> fileReaderService.findFiles(missingPath)
        );
    }

    @Test
    void emptyFileShouldThrowImportException() throws IOException {

        Path emptyFile = tempDir.resolve("empty.txt");
        Files.createFile(emptyFile);

        assertThrows(
                ImportException.class,
                () -> fileReaderService.readContent(emptyFile)
        );
    }

    @Test
    void pdfFileShouldBeRecognizedAsUnsupported() throws IOException {

        Path pdfFile = tempDir.resolve("report.pdf");
        Files.createFile(pdfFile);

        assertFalse(fileReaderService.isSupportedFile(pdfFile));
    }

    @Test
    void shouldFindFilesInSubdirectories() throws IOException {

        Path subDirectory = Files.createDirectory(
                tempDir.resolve("subfolder")
        );

        Path textFile = Files.createFile(
                tempDir.resolve("notes.txt")
        );

        Path markdownFile = Files.createFile(
                subDirectory.resolve("instructions.md")
        );

        Path pdfFile = Files.createFile(
                subDirectory.resolve("report.pdf")
        );

        List<Path> files = fileReaderService.findFiles(tempDir);

        assertEquals(3, files.size());
        assertTrue(files.contains(textFile));
        assertTrue(files.contains(markdownFile));
        assertTrue(files.contains(pdfFile));
    }
}
