package ingest;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class ContentHasherTest {

    private final ContentHasher contentHasher = new ContentHasher();

    @Test
    void sameTextShouldProduceSameHash() {

        String firstHash = contentHasher.calculateHash("Java");
        String secondHash = contentHasher.calculateHash("Java");

        assertEquals(firstHash, secondHash);
    }

    @Test
    void differentTextShouldProduceDifferentHashes() {

        String firstHash = contentHasher.calculateHash("Java");
        String secondHash = contentHasher.calculateHash("ContentHasherTest");

        assertNotEquals(firstHash, secondHash);
    }
}
