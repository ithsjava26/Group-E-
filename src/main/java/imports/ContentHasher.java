package imports;

import exception.ImportException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * Calculates SHA-256 hashes for textual content.
 * Content is encoded using UTF-8 before hashing, and the resulting digest is
 * returned as a hexadecimal string. The generated hash is deterministic for the
 * same input and can be used to detect unchanged or duplicate document content.
 */
public class ContentHasher {

    public String calculateHash(String content) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            byte[] hashBytes = digest.digest(
                    content.getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(hashBytes);

        } catch (NoSuchAlgorithmException e) {
            throw new ImportException(
                    "Could not calculate file hash.", e
            );
        }
    }
}
