package com.wildforest.guardian.service;

import com.wildforest.guardian.config.AppProperties;
import com.wildforest.guardian.exception.ApiException;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class StorageService {
    private static final Logger log = LoggerFactory.getLogger(StorageService.class);
    private static final Set<String> CATEGORIES = Set.of("satellite", "camera-trap", "evidence", "restoration");

    private final AppProperties properties;
    private Path root;

    public StorageService(AppProperties properties) {
        this.properties = properties;
    }

    @PostConstruct
    void init() {
        try {
            root = Path.of(properties.getStorage().getDir()).toAbsolutePath().normalize();
            Files.createDirectories(root);
            log.info("Upload storage initialised at {}", root);
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to initialise upload storage directory", ex);
        }
    }

    public record StoredFile(String key, String contentType, long size, String sha256,
                             Integer width, Integer height, String originalName) {}

    public StoredFile saveImage(MultipartFile file, String category) {
        return save(file, category, true);
    }

    public StoredFile saveEvidence(MultipartFile file, String category) {
        return save(file, category, false);
    }

    private StoredFile save(MultipartFile file, String category, boolean imageOnly) {
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("Uploaded file is empty");
        }
        if (!CATEGORIES.contains(category)) {
            throw ApiException.badRequest("Unknown storage category");
        }
        long limit = properties.getStorage().getMaxBytes();
        if (file.getSize() > limit) {
            throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE, "File exceeds the configured upload limit of " + limit + " bytes");
        }
        try {
            byte[] bytes = file.getBytes();
            String detected = detectContentType(bytes);
            if (detected == null) {
                throw ApiException.badRequest("Unsupported file signature (allowed: PNG, JPEG, WEBP, PDF for evidence)");
            }
            boolean image = detected.startsWith("image/");
            if (imageOnly && !image) {
                throw ApiException.badRequest("This endpoint only accepts image uploads (PNG, JPEG, WEBP)");
            }
            if (!image && !"application/pdf".equals(detected)) {
                throw ApiException.badRequest("Unsupported evidence file type");
            }
            String ext = extensionFor(detected, file.getOriginalFilename());
            String key = category + "/" + UUID.randomUUID() + ext;
            Path target = safePath(key);
            Files.createDirectories(target.getParent());
            Files.write(target, bytes, StandardOpenOption.CREATE_NEW);
            Integer width = null, height = null;
            if (image) {
                BufferedImage img = ImageIO.read(new ByteArrayInputStream(bytes));
                if (img != null) {
                    width = img.getWidth();
                    height = img.getHeight();
                }
            }
            String original = file.getOriginalFilename() == null ? "upload" + ext
                    : file.getOriginalFilename().replaceAll("[^A-Za-z0-9._-]", "_");
            return new StoredFile(key, detected, bytes.length, sha256(bytes), width, height, original);
        } catch (ApiException ex) {
            throw ex;
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to store uploaded file", ex);
        }
    }

    public StoredFile saveBytes(byte[] bytes, String category, String contentType, String originalName) {
        if (bytes == null || bytes.length == 0) throw ApiException.badRequest("File content is empty");
        if (!CATEGORIES.contains(category)) throw ApiException.badRequest("Unknown storage category");
        if (bytes.length > properties.getStorage().getMaxBytes()) {
            throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE, "File exceeds the configured upload limit");
        }
        String ext = extensionFor(contentType, originalName);
        String key = category + "/" + UUID.randomUUID() + ext;
        try {
            Path target = safePath(key);
            Files.createDirectories(target.getParent());
            Files.write(target, bytes, StandardOpenOption.CREATE_NEW);
            Integer width = null, height = null;
            if (contentType.startsWith("image/")) {
                BufferedImage img = ImageIO.read(new ByteArrayInputStream(bytes));
                if (img != null) {
                    width = img.getWidth();
                    height = img.getHeight();
                }
            }
            return new StoredFile(key, contentType, bytes.length, sha256(bytes), width, height,
                    originalName == null ? "generated" + ext : originalName);
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to store generated file", ex);
        }
    }

    public byte[] read(String key) {
        try {
            return Files.readAllBytes(safePath(key));
        } catch (IOException ex) {
            throw ApiException.notFound("Stored file not found");
        }
    }

    private Path safePath(String key) {
        if (key == null || !key.matches("^[a-z-]+/[A-Za-z0-9.-]+$")) {
            throw ApiException.badRequest("Invalid storage key");
        }
        Path resolved = root.resolve(key).normalize();
        if (!resolved.startsWith(root)) {
            throw ApiException.forbidden("Invalid storage path");
        }
        return resolved;
    }

    private String detectContentType(byte[] b) {
        if (b.length >= 8 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G') return "image/png";
        if (b.length >= 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) return "image/jpeg";
        if (b.length >= 12 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P') return "image/webp";
        if (b.length >= 4 && b[0] == '%' && b[1] == 'P' && b[2] == 'D' && b[3] == 'F') return "application/pdf";
        return null;
    }

    private String extensionFor(String contentType, String originalName) {
        return switch (contentType) {
            case "image/png" -> ".png";
            case "image/jpeg" -> ".jpg";
            case "image/webp" -> ".webp";
            case "application/pdf" -> ".pdf";
            default -> {
                String name = originalName == null ? "" : originalName.toLowerCase(Locale.ROOT);
                if (name.endsWith(".png")) yield ".png";
                if (name.endsWith(".jpg") || name.endsWith(".jpeg")) yield ".jpg";
                if (name.endsWith(".pdf")) yield ".pdf";
                yield ".bin";
            }
        };
    }

    public static String sha256(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (Exception ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }
}
