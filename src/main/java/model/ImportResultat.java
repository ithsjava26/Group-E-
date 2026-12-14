package model;

public record ImportResultat(
        String fileName,
        ImportStatus status,
        String message
) {
}
