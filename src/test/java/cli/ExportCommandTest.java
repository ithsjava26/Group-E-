package cli;

import exception.DocSearchException;
import model.SearchHit;
import model.SourceDocument;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Needs no services: the search hit and the document are given by the test. */
class ExportCommandTest {

    private static final String CONTENT = "# Cooking Pasta\n\nBoil the pasta in salted water. Å, ä och ö.\n";

    @TempDir
    Path tempDir;

    private final ExportCommand command = new ExportCommand(
            number -> new SearchHit("pasta.md", "Boil the pasta", 0.9, 0, "doc-pasta"),
            id -> id.equals("doc-pasta") ? Optional.of(pasta()) : Optional.empty());

    private static SourceDocument pasta() {
        Instant now = Instant.now();
        return new SourceDocument("doc-pasta", "pasta.md", "/docs/pasta.md", "md", CONTENT, "hash", now, now);
    }

    @Test
    void savesTheWholeDocumentNotOnlyTheHit() throws IOException {
        Path file = tempDir.resolve("file.txt");

        String output = command.run("1 " + file);

        assertEquals(CONTENT, Files.readString(file));
        assertTrue(output.startsWith("Exported pasta.md"));
    }

    @Test
    void folderKeepsTheOriginalFileName() throws IOException {
        command.run("1 " + tempDir);

        assertEquals(CONTENT, Files.readString(tempDir.resolve("pasta.md")));
    }

    @Test
    void pathMayHaveQuotesAndSpaces() throws IOException {
        Path file = tempDir.resolve("my file.txt");

        command.run("1 \"" + file + "\"");

        assertEquals(CONTENT, Files.readString(file));
    }

    @Test
    void existingFileIsNotOverwritten() throws IOException {
        Path file = tempDir.resolve("file.txt");
        Files.writeString(file, "my own notes");

        assertThrows(DocSearchException.class, () -> command.run("1 " + file));

        assertEquals("my own notes", Files.readString(file));
    }

    @Test
    void missingFolderGivesClearError() {
        Path file = tempDir.resolve("missing").resolve("file.txt");

        assertThrows(DocSearchException.class, () -> command.run("1 " + file));

        assertFalse(Files.exists(file));
    }

    @Test
    void missingDocumentGivesClearError() {
        ExportCommand empty = new ExportCommand(
                number -> new SearchHit("gone.md", "text", 0.9, 0, "doc-gone"),
                id -> Optional.empty());

        assertThrows(DocSearchException.class, () -> empty.run("1 " + tempDir.resolve("file.txt")));
    }

    @Test
    void wrongInputGivesHelp() {
        assertTrue(command.run("").startsWith("Usage"));
        assertTrue(command.run("1").startsWith("Usage"));
        assertThrows(DocSearchException.class, () -> command.run("one file.txt"));
    }
}