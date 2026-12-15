package imports;

import exception.ImportException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/**
 * Finds and reads {@code .txt} and {@code .md} files, including in subdirectories.
 * Import errors are reported as {@link ImportException}.
 */
public class FileReaderService {

    public List<Path> findSupportedFiles(Path path) {

        if (!Files.exists(path)) {
            throw new ImportException(
                    "The specified path does not exist: " + path
            );
        }

        if (Files.isRegularFile(path)) {

            if (isSupportedFile(path)) {
                return List.of(path);
            }

            throw new ImportException(
                    "Unsupported file format: " + path
            );
        }

        if (Files.isDirectory(path)) {

            List<Path> supportedFiles = new ArrayList<>();

            try (Stream<Path> paths = Files.walk(path)) {

                paths.filter(Files::isRegularFile)
                        .filter(this::isSupportedFile)
                        .forEach(supportedFiles::add);

            } catch (IOException e) {
                throw new ImportException(
                        "Could not read directory: " + path, e
                );
            }

            return supportedFiles;
        }

        throw new ImportException(
                "The path is neither a file nor a directory: " + path
        );
    }

    public String readContent(Path path) {

        try {

            String content = Files.readString(
                    path,
                    StandardCharsets.UTF_8
            );

            if (content.isBlank()) {
                throw new ImportException(
                        "The file is empty: " + path
                );
            }

            return content;

        } catch (IOException e) {
            throw new ImportException(
                    "Could not read file: " + path, e
            );
        }
    }

    private boolean isSupportedFile(Path path) {

        String fileName = path.getFileName()
                .toString()
                .toLowerCase(Locale.ROOT);

        return fileName.endsWith(".txt")
                || fileName.endsWith(".md");
    }
}
