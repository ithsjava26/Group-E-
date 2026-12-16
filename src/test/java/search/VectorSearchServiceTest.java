package search;

import model.SearchHit;
import org.junit.jupiter.api.Test;
import search.VectorSearchService.Candidate;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VectorSearchServiceTest {

    private final VectorSearchService service = new VectorSearchService();

    @Test
    void orthogonalVectorsGiveZero() {
        double result = VectorSearchService.cosine(List.of(1.0, 0.0), List.of(0.0, 1.0));

        assertEquals(0.0, result, 0.0001);
    }

    @Test
    void sameVectorGivesOne() {
        double result = VectorSearchService.cosine(List.of(1.0, 2.0, 3.0), List.of(1.0, 2.0, 3.0));

        assertEquals(1.0, result, 0.0001);
    }

    @Test
    void oppositeVectorsGiveMinusOne() {
        double result = VectorSearchService.cosine(List.of(1.0, 0.0), List.of(-1.0, 0.0));

        assertEquals(-1.0, result, 0.0001);
    }

    @Test
    void lengthOfVectorDoesNotMatter() {
        double result = VectorSearchService.cosine(List.of(1.0, 2.0), List.of(10.0, 20.0));

        assertEquals(1.0, result, 0.0001);
    }

    @Test
    void differentLengthsThrowException() {
        assertThrows(IllegalArgumentException.class,
                () -> VectorSearchService.cosine(List.of(1.0, 0.0), List.of(1.0, 0.0, 0.0)));
    }

    @Test
    void zeroVectorGivesZero() {
        double result = VectorSearchService.cosine(List.of(0.0, 0.0), List.of(1.0, 1.0));

        assertEquals(0.0, result, 0.0001);
    }

    @Test
    void rankPutsBestHitFirst() {
        List<Candidate> candidates = List.of(
                candidate("unrelated.txt", List.of(0.0, 1.0)),
                candidate("best.txt", List.of(1.0, 0.0)),
                candidate("close.txt", List.of(1.0, 1.0)));

        List<SearchHit> hits = service.rank(List.of(1.0, 0.0), candidates, 3);

        assertEquals(3, hits.size());
        assertEquals("best.txt", hits.get(0).fileName());
        assertEquals("close.txt", hits.get(1).fileName());
        assertEquals("unrelated.txt", hits.get(2).fileName());
        assertTrue(hits.get(0).score() > hits.get(1).score());
        assertTrue(hits.get(1).score() > hits.get(2).score());
    }

    @Test
    void rankReturnsAtMostTopNHits() {
        List<Candidate> candidates = List.of(
                candidate("a.txt", List.of(1.0, 0.0)),
                candidate("b.txt", List.of(1.0, 1.0)),
                candidate("c.txt", List.of(0.0, 1.0)));

        List<SearchHit> hits = service.rank(List.of(1.0, 0.0), candidates, 2);

        assertEquals(2, hits.size());
        assertEquals("a.txt", hits.get(0).fileName());
        assertEquals("b.txt", hits.get(1).fileName());
    }

    @Test
    void rankReturnsAllWhenTopNIsLargerThanCandidates() {
        List<Candidate> candidates = List.of(candidate("a.txt", List.of(1.0, 0.0)));

        List<SearchHit> hits = service.rank(List.of(1.0, 0.0), candidates, 10);

        assertEquals(1, hits.size());
    }

    @Test
    void rankCopiesFieldsToHit() {
        Candidate candidate = new Candidate("notes.md", "some text", List.of(1.0, 0.0), 4, "doc-1");

        SearchHit hit = service.rank(List.of(1.0, 0.0), List.of(candidate), 1).get(0);

        assertEquals("notes.md", hit.fileName());
        assertEquals("some text", hit.text());
        assertEquals(4, hit.chunkIndex());
        assertEquals("doc-1", hit.documentId());
        assertEquals(1.0, hit.score(), 0.0001);
    }

    @Test
    void rankWithNoCandidatesGivesEmptyList() {
        assertTrue(service.rank(List.of(1.0, 0.0), List.of(), 5).isEmpty());
    }

    @Test
    void rankWithNullCandidatesGivesEmptyList() {
        assertTrue(service.rank(List.of(1.0, 0.0), null, 5).isEmpty());
    }

    @Test
    void topNOfZeroThrowsException() {
        assertThrows(IllegalArgumentException.class,
                () -> service.rank(List.of(1.0, 0.0), List.of(), 0));
    }

    @Test
    void emptyQueryVectorThrowsException() {
        assertThrows(IllegalArgumentException.class,
                () -> service.rank(List.of(), List.of(), 5));
    }

    private static Candidate candidate(String fileName, List<Double> vector) {
        return new Candidate(fileName, "text of " + fileName, vector, 0, "doc-" + fileName);
    }
}