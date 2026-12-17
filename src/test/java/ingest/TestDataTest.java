package ingest;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks that the documents in the testdata folder are present and shaped as the
 * demo expects (chunk counts, empty file, duplicate file). Needs no external services.
 */
class TestDataTest {

    private static final Path TESTDATA = Path.of("testdata");
    private static final int CHUNK_SIZE = 250;
    private static final int CHUNK_OVERLAP = 30;

    @ParameterizedTest
    @ValueSource(strings = {
            "cats.md",
            "cats-copy.md",
            "dogs.md",
            "cooking-pasta.md",
            "java-programming.md",
            "empty.md",
            "football-history.pdf"
    })
    void expectedFileExists(String fileName) {
        assertTrue(Files.isRegularFile(TESTDATA.resolve(fileName)),
                fileName + " should exist in testdata/");
    }

    @ParameterizedTest
    @CsvSource({
            "cats.md, 3",
            "dogs.md, 2",
            "cooking-pasta.md, 1",
            "java-programming.md, 2",
            "empty.md, 0"
    })
    void chunkCountMatchesExpectation(String fileName, int expectedChunks) throws IOException {
        String text = Files.readString(TESTDATA.resolve(fileName));

        int chunks = Chunker.chunk(text, CHUNK_SIZE, CHUNK_OVERLAP).size();

        assertEquals(expectedChunks, chunks, fileName + " chunk count");
    }

    @Test
    void duplicateFileHasSameContentAsOriginal() throws IOException {
        String original = Files.readString(TESTDATA.resolve("cats.md"));
        String copy = Files.readString(TESTDATA.resolve("cats-copy.md"));

        assertEquals(original, copy);
    }

    @Test
    void emptyFileIsReallyEmpty() throws IOException {
        assertEquals(0, Files.size(TESTDATA.resolve("empty.md")));
    }
}