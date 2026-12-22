package com.insurance.document.storage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import com.insurance.document.exception.FileStorageException;
import com.insurance.document.exception.InvalidDocumentException;

@Service
public class FileStorageService {

    private final Path storageRoot;
    private final Set<String> allowedContentTypes;
    private final long maxFileSizeBytes;

    public FileStorageService(
            @Value("${document.storage.path:./storage/documents}") String storagePath,
            @Value("${document.allowed-content-types}") String allowedContentTypes,
            @Value("${document.max-file-size-bytes:10485760}") long maxFileSizeBytes) {

        this.storageRoot = Paths.get(storagePath).toAbsolutePath().normalize();
        this.allowedContentTypes = Arrays.stream(allowedContentTypes.split(","))
                .map(String::trim)
                .map(String::toLowerCase)
                .collect(Collectors.toSet());
        this.maxFileSizeBytes = maxFileSizeBytes;

        try {
            Files.createDirectories(this.storageRoot);
        } catch (IOException ex) {
            throw new FileStorageException("Could not initialize file storage", ex);
        }
    }

    public StoredFileInfo store(MultipartFile file, byte[] content) {
        String originalFileName = sanitizeFileName(file.getOriginalFilename());
        String contentType = normalizeContentType(file.getContentType());

        validateFile(content, originalFileName, contentType);

        String extension = extractExtension(originalFileName);
        String storedFileName = UUID.randomUUID() + extension;
        Path targetPath = storageRoot.resolve(storedFileName).normalize();

        if (!targetPath.startsWith(storageRoot)) {
            throw new InvalidDocumentException("Invalid storage path detected");
        }

        try {
            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);
            String checksum = calculateSha256(content);
            return new StoredFileInfo(storedFileName, contentType, content.length, checksum);
        } catch (IOException ex) {
            throw new FileStorageException("Unable to store file", ex);
        }
    }

    public Resource loadAsResource(String storedFileName) {
        try {
            Path path = storageRoot.resolve(storedFileName).normalize();
            if (!path.startsWith(storageRoot)) {
                throw new InvalidDocumentException("Invalid file path");
            }

            Resource resource = new UrlResource(path.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new FileStorageException("File not found or unreadable");
            }
            return resource;
        } catch (IOException ex) {
            throw new FileStorageException("Unable to read stored file", ex);
        }
    }

    public void delete(String storedFileName) {
        try {
            Path path = storageRoot.resolve(storedFileName).normalize();
            if (path.startsWith(storageRoot)) {
                Files.deleteIfExists(path);
            }
        } catch (IOException ex) {
            throw new FileStorageException("Unable to delete file", ex);
        }
    }

    private void validateFile(byte[] content, String fileName, String contentType) {
        if (content == null || content.length == 0) {
            throw new InvalidDocumentException("Uploaded file is empty");
        }

        if (content.length > maxFileSizeBytes) {
            throw new InvalidDocumentException("File exceeds maximum allowed size");
        }

        if (!allowedContentTypes.contains(contentType.toLowerCase(Locale.ROOT))) {
            throw new InvalidDocumentException("Unsupported content type: " + contentType);
        }

        if (fileName.contains("..")) {
            throw new InvalidDocumentException("Invalid file name");
        }
    }

    private String sanitizeFileName(String fileName) {
        if (!StringUtils.hasText(fileName)) {
            throw new InvalidDocumentException("File name is required");
        }

        String cleanName = Paths.get(fileName).getFileName().toString();
        if (!StringUtils.hasText(cleanName)) {
            throw new InvalidDocumentException("File name is invalid");
        }
        return cleanName;
    }

    private String normalizeContentType(String contentType) {
        if (!StringUtils.hasText(contentType)) {
            return "application/octet-stream";
        }
        return contentType.trim();
    }

    private String extractExtension(String fileName) {
        int index = fileName.lastIndexOf('.');
        return index >= 0 ? fileName.substring(index) : "";
    }

    private String calculateSha256(byte[] bytes) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(bytes));
        } catch (NoSuchAlgorithmException ex) {
            throw new FileStorageException("Unable to calculate checksum", ex);
        }
    }
}
