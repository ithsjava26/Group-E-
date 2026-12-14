package ingest;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Splits a text into overlapping chunks of words.
        */
public class Chunker {

    public static List<String> chunk(String text, int size, int overlap) {

        if (size <= 0 || overlap < 0 || overlap >= size) {
            throw new IllegalArgumentException("Invalid chunk size or overlap");
        }

        List<String> chunks = new ArrayList<>();


        if (text == null || text.isBlank()) {
            return chunks;
        }


        String[] words = text.strip().split("\\s+");


        int step = size - overlap;

        for (int start = 0; start < words.length; start += step) {
            int end = Math.min(start + size, words.length);

            chunks.add(String.join(" ", Arrays.copyOfRange(words, start, end)));


            if (end == words.length) {
                break;
            }
        }
        return chunks;
    }

    public static void main() {
        String text = "We store all documents in MongoDB and search with vectors";
        List<String> chunks = chunk(text, 4, 1);

        for (int i = 0; i < chunks.size(); i++) {
            IO.println("Chunk " + (i + 1) + ": " + chunks.get(i));
        }
    }
}