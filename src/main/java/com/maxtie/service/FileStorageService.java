package com.maxtie.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Set;
import java.util.UUID;

@lombok.extern.slf4j.Slf4j
@Service
public class FileStorageService {

    private static final Set<String> ALLOWED_TYPES =
        Set.of("image/png", "image/jpeg");

    private final Path root;
    private final String publicPath;
    private final long maxSize;

    public FileStorageService(
        @Value("${app.upload.dir}") String uploadDir,
        @Value("${app.upload.public-path}") String publicPath,
        @Value("${app.upload.max-size-bytes}") long maxSize
    ) {
        this.root = Paths.get(uploadDir).toAbsolutePath().normalize();
        this.publicPath = publicPath;
        this.maxSize = maxSize;
        try {
            Files.createDirectories(this.root);
            log.info("Storing uploaded files in {}", this.root);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not create upload directory", e);
        }
    }

    /** Store an uploaded image and return the public URL path to it. */
    public String storeImage(MultipartFile file) {
        if (file == null || file.isEmpty())
            throw new IllegalArgumentException("No file provided");
        if (file.getSize() > maxSize)
            throw new IllegalArgumentException("File exceeds maximum size of " + (maxSize / 1024 / 1024) + "MB");

        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_TYPES.contains(contentType.toLowerCase()))
            throw new IllegalArgumentException("Unsupported file type. Allowed: PNG, JPG");

        String ext = switch (contentType.toLowerCase()) {
            case "image/png" -> ".png";
            case "image/jpeg" -> ".jpg";
            default -> "";
        };
        String filename = UUID.randomUUID() + ext;
        Path target = root.resolve(filename).normalize();
        if (!target.startsWith(root))
            throw new IllegalArgumentException("Invalid file path");

        try {
            file.transferTo(target);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to store file", e);
        }
        return publicPath + filename;
    }
}
