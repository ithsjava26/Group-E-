package ingest;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChunkerTest {

    @Test
    void splitsTextIntoOverlappingChunks() {
        String text = "We store all documents in MongoDB and search with vectors";

        List<String> chunks = Chunker.chunk(text, 4, 1);

        assertEquals(3, chunks.size());
        assertEquals("We store all documents", chunks.get(0));
        assertEquals("documents in MongoDB and", chunks.get(1));
        assertEquals("and search with vectors", chunks.get(2));
    }

    @Test
    void emptyTextGivesNoChunks() {
        assertTrue(Chunker.chunk("", 4, 1).isEmpty());
    }

    @Test
    void blankTextGivesNoChunks() {
        assertTrue(Chunker.chunk("   ", 4, 1).isEmpty());
    }

    @Test
    void nullTextGivesNoChunks() {
        assertTrue(Chunker.chunk(null, 4, 1).isEmpty());
    }

    @Test
    void shortTextGivesOneChunk() {
        List<String> chunks = Chunker.chunk("Hello world", 250, 30);

        assertEquals(1, chunks.size());
        assertEquals("Hello world", chunks.get(0));
    }

    @Test
    void longTextGivesChunksOfCorrectSizeAndOverlap() {
        String text = IntStream.range(0, 600)
                .mapToObj(i -> "word" + i)
                .collect(Collectors.joining(" "));

        List<String> chunks = Chunker.chunk(text, 250, 30);

        assertEquals(3, chunks.size());
        assertEquals(250, chunks.get(0).split(" ").length);
        assertEquals(250, chunks.get(1).split(" ").length);
        assertEquals(160, chunks.get(2).split(" ").length);


        assertTrue(chunks.get(1).startsWith("word220 "));
    }

    @Test
    void overlapEqualToSizeThrowsException() {
        assertThrows(IllegalArgumentException.class, () -> Chunker.chunk("a b c", 4, 4));
    }

    @Test
    void negativeOverlapThrowsException() {
        assertThrows(IllegalArgumentException.class, () -> Chunker.chunk("a b c", 4, -1));
    }

    @Test
    void sizeZeroThrowsException() {
        assertThrows(IllegalArgumentException.class, () -> Chunker.chunk("a b c", 0, 0));
    }
}