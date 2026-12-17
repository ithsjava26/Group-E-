package ingest;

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
 * Finds and reads files from a directory or a single path.
 */
public class FileReaderService {

    public List<Path> findFiles(Path path) {

        if (!Files.exists(path)) {
            throw new ImportException(
                    "The specified path does not exist: " + path
            );
        }

        if (Files.isRegularFile(path)) {
            return List.of(path);
        }

        if (Files.isDirectory(path)) {

            List<Path> files = new ArrayList<>();

            try (Stream<Path> paths = Files.walk(path)) {
                paths.filter(Files::isRegularFile)
                        .forEach(files::add);

            } catch (IOException e) {
                throw new ImportException(
                        "Could not read directory: " + path, e
                );
            }

            return files;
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

    public boolean isSupportedFile(Path path) {

        String fileName = path.getFileName()
                .toString()
                .toLowerCase(Locale.ROOT);

        return fileName.endsWith(".txt")
                || fileName.endsWith(".md");
    }
}

