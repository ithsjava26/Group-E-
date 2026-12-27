package cli;

import exception.DocSearchException;
import model.SearchHit;
import model.SourceDocument;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.IntFunction;

/**
 * "export <n> <path>" gets the whole document behind hit number n of the latest search from MongoDB
 * and saves it as a text file on this computer. If the path is a folder, the file keeps its own name.
 * An existing file is never overwritten.
 */
public class ExportCommand implements Command {

    private final IntFunction<SearchHit> hitByNumber;
    private final Function<String, Optional<SourceDocument>> documentById;

    /**
     * @param hitByNumber  usually searchService::lastHit
     * @param documentById usually documentRepository::findById
     */
    public ExportCommand(IntFunction<SearchHit> hitByNumber,
                         Function<String, Optional<SourceDocument>> documentById) {
        this.hitByNumber = hitByNumber;
        this.documentById = documentById;
    }

    @Override
    public String name() {
        return "export";
    }

    @Override
    public String description() {
        return "Save the whole document of a search result as a file, e.g. export 1 result.txt";
    }

    @Override
    public String run(String input) {
        String[] parts = input.strip().split("\\s+", 2);
        if (parts.length < 2) {
            return "Usage: export <result number> <path>";
        }

        SearchHit hit = hitByNumber.apply(toNumber(parts[0]));
        SourceDocument document = documentById.apply(hit.documentId())
                .orElseThrow(() -> new DocSearchException(
                        "The document " + hit.fileName() + " is no longer in MongoDB"));

        Path target = toPath(parts[1]);
        if (Files.isDirectory(target)) {
            target = target.resolve(document.fileName());
        }
        save(document.content(), target);

        return "Exported " + document.fileName() + " from MongoDB to " + target.toAbsolutePath();
    }

    private static int toNumber(String text) {
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            throw new DocSearchException("Type a number from the search results, e.g. 'export 1 result.txt'");
        }
    }

    /** Windows adds quotes with "Copy as path", so they are removed. */
    private static Path toPath(String text) {
        try {
            return Path.of(text.replace("\"", "").strip());
        } catch (InvalidPathException e) {
            throw new DocSearchException("Not a valid path: " + text, e);
        }
    }

    private static void save(String content, Path target) {
        try {
            // CREATE_NEW fails if the file already exists, so nothing is overwritten by mistake
            Files.writeString(target, content, StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW);
        } catch (FileAlreadyExistsException e) {
            throw new DocSearchException("The file already exists, choose another name: " + target, e);
        } catch (IOException e) {
            throw new DocSearchException("Could not save the file (does the folder exist?): " + target, e);
        }
    }
}