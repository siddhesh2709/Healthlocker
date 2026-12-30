package com.healthlocker.records;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.UUID;

@Component
public class LocalMedicalDocumentStorage {
    private final Path directory;
    private final long maxFileSizeBytes;

    public LocalMedicalDocumentStorage(
            @Value("${healthlocker.storage.local-directory:./data/medical-records}") String directory,
            @Value("${healthlocker.storage.max-file-size-bytes:10485760}") long maxFileSizeBytes) {
        this.directory = Path.of(directory).toAbsolutePath().normalize();
        this.maxFileSizeBytes = maxFileSizeBytes;
    }

    public StoredDocument store(MultipartFile upload) throws IOException {
        if (upload.isEmpty()) throw new IllegalArgumentException("The selected file is empty.");
        if (upload.getSize() > maxFileSizeBytes) {
            throw new IllegalArgumentException("The selected file exceeds the 10 MB limit.");
        }

        String fileName = safeFileName(upload.getOriginalFilename());
        String extension = extension(fileName);
        byte[] content = upload.getBytes();
        String contentType = detectedContentType(content);
        if (contentType == null || !contentType.equals(contentTypeFor(extension))) {
            throw new IllegalArgumentException("Choose a valid PDF, JPG, JPEG, or PNG file.");
        }

        String declaredType = upload.getContentType();
        if (declaredType != null && !declaredType.equalsIgnoreCase(contentType)
                && !declaredType.equalsIgnoreCase("application/octet-stream")) {
            throw new IllegalArgumentException("The file type does not match its contents.");
        }

        Files.createDirectories(directory);
        String storageKey = UUID.randomUUID() + extension;
        Path target = resolve(storageKey);
        Path temporary = Files.createTempFile(directory, "medical-upload-", ".tmp");
        try {
            Files.write(temporary, content);
            try {
                Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporary, target);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
        return new StoredDocument(storageKey, fileName, contentType, content.length);
    }

    public Path load(String storageKey) throws IOException {
        Path path = resolve(storageKey);
        if (!Files.isRegularFile(path)) throw new IOException("The stored medical document is unavailable.");
        return path;
    }

    public void delete(String storageKey) throws IOException {
        Files.deleteIfExists(resolve(storageKey));
    }

    private Path resolve(String storageKey) {
        if (storageKey == null || !storageKey.matches("[0-9a-fA-F-]{36}\\.(pdf|jpg|jpeg|png)")) {
            throw new IllegalArgumentException("Invalid medical document storage key.");
        }
        Path resolved = directory.resolve(storageKey).normalize();
        if (!resolved.getParent().equals(directory)) {
            throw new IllegalArgumentException("Invalid medical document storage key.");
        }
        return resolved;
    }

    private String safeFileName(String originalName) {
        String normalized = originalName == null ? "medical-document" : originalName.replace('\\', '/');
        normalized = normalized.substring(normalized.lastIndexOf('/') + 1)
                .replaceAll("[\\p{Cntrl}]", "_")
                .trim();
        if (normalized.isEmpty()) normalized = "medical-document";
        if (normalized.length() > 255) normalized = normalized.substring(0, 255);
        return normalized;
    }

    private String extension(String fileName) {
        int dot = fileName.lastIndexOf('.');
        if (dot < 0) throw new IllegalArgumentException("Choose a PDF, JPG, JPEG, or PNG file.");
        String extension = fileName.substring(dot).toLowerCase(Locale.ROOT);
        if (!extension.matches("\\.(pdf|jpg|jpeg|png)")) {
            throw new IllegalArgumentException("Choose a PDF, JPG, JPEG, or PNG file.");
        }
        return extension;
    }

    private String contentTypeFor(String extension) {
        return switch (extension) {
            case ".pdf" -> "application/pdf";
            case ".jpg", ".jpeg" -> "image/jpeg";
            case ".png" -> "image/png";
            default -> null;
        };
    }

    private String detectedContentType(byte[] content) {
        if (content.length >= 5 && content[0] == '%' && content[1] == 'P'
                && content[2] == 'D' && content[3] == 'F' && content[4] == '-') {
            return "application/pdf";
        }
        if (content.length >= 8 && (content[0] & 0xff) == 0x89
                && content[1] == 'P' && content[2] == 'N' && content[3] == 'G'
                && (content[4] & 0xff) == 0x0d && (content[5] & 0xff) == 0x0a
                && (content[6] & 0xff) == 0x1a && (content[7] & 0xff) == 0x0a) {
            return "image/png";
        }
        if (content.length >= 3 && (content[0] & 0xff) == 0xff
                && (content[1] & 0xff) == 0xd8 && (content[2] & 0xff) == 0xff) {
            return "image/jpeg";
        }
        return null;
    }

    public record StoredDocument(String storageKey, String fileName, String contentType, long size) {}
}
