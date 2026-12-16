package com.advising.planner.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Handles secure local disk storage and strict validation for uploaded files (Advisor PDF CVs).
 */
@Service
public class FileStorageService {

    public static final long MAX_CV_SIZE_BYTES = 5L * 1024 * 1024; // 5 MB
    public static final long MAX_AVATAR_SIZE_BYTES = 2L * 1024 * 1024; // 2 MB

    private static final byte[] PDF_MAGIC_HEADER = new byte[]{0x25, 0x50, 0x44, 0x46, 0x2D}; // %PDF-
    private static final Set<String> ALLOWED_PDF_CONTENT_TYPES = Set.of(
            "application/pdf",
            "application/x-pdf",
            "application/octet-stream"
    );
    private static final Set<String> ALLOWED_AVATAR_EXTENSIONS = Set.of(".jpg", ".jpeg", ".png", ".webp");
    private static final Set<String> ALLOWED_AVATAR_CONTENT_TYPES = Set.of(
            "image/jpeg",
            "image/jpg",
            "image/png",
            "image/webp"
    );

    private final Path cvsDir;
    private final Path avatarsDir;

    public FileStorageService(@Value("${edupath.upload.dir:uploads}") String uploadDir) {
        Path root = Paths.get(uploadDir).toAbsolutePath().normalize();
        this.cvsDir = root.resolve("cvs").normalize();
        this.avatarsDir = root.resolve("avatars").normalize();
    }

    /**
     * Strictly validates and stores an uploaded Advisor CV PDF using a UUID filename.
     *
     * @return relative URL path (e.g. "/uploads/cvs/<uuid>.pdf")
     */
    public String storeAdvisorCv(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("CV PDF file is required.");
        }
        if (file.getSize() > MAX_CV_SIZE_BYTES) {
            throw new IllegalArgumentException("CV file exceeds the maximum allowed size of 5 MB.");
        }

        String rawFilename = file.getOriginalFilename();
        if (rawFilename == null || rawFilename.isBlank()) {
            throw new IllegalArgumentException("Uploaded CV must have a valid .pdf filename.");
        }

        String cleanedName = StringUtils.cleanPath(rawFilename);
        if (cleanedName.contains("..") || cleanedName.contains("/") || cleanedName.contains("\\")) {
            throw new IllegalArgumentException("Invalid filename detected in uploaded CV.");
        }

        if (!cleanedName.toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            throw new IllegalArgumentException("Only PDF (.pdf) CV files are accepted.");
        }

        String contentType = file.getContentType();
        if (contentType != null && !contentType.isBlank()) {
            String normalizedType = contentType.trim().toLowerCase(Locale.ROOT);
            if (!ALLOWED_PDF_CONTENT_TYPES.contains(normalizedType)) {
                throw new IllegalArgumentException("Unsupported file type '" + contentType + "'. Please upload a valid PDF.");
            }
        }

        verifyPdfMagicBytes(file);

        String safeFilename = UUID.randomUUID() + ".pdf";
        try {
            Files.createDirectories(cvsDir);
            Path target = cvsDir.resolve(safeFilename).normalize();
            if (!target.startsWith(cvsDir)) {
                throw new IllegalArgumentException("Invalid storage path for uploaded CV.");
            }
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }
            return "/uploads/cvs/" + safeFilename;
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to store uploaded CV file.", ex);
        }
    }

    private void verifyPdfMagicBytes(MultipartFile file) {
        try (InputStream in = file.getInputStream()) {
            byte[] header = in.readNBytes(PDF_MAGIC_HEADER.length);
            if (header.length < PDF_MAGIC_HEADER.length) {
                throw new IllegalArgumentException("Uploaded file is not a valid PDF document.");
            }
            for (int i = 0; i < PDF_MAGIC_HEADER.length; i++) {
                if (header[i] != PDF_MAGIC_HEADER[i]) {
                    throw new IllegalArgumentException("Uploaded file is not a valid PDF document.");
                }
            }
        } catch (IOException ex) {
            throw new IllegalArgumentException("Unable to inspect uploaded CV file.");
        }
    }

    /**
     * Strictly validates and stores a user profile avatar (JPG/PNG/WebP, max 2 MB) using a UUID filename.
     *
     * @return relative URL path (e.g. "/uploads/avatars/<uuid>.png")
     */
    public String storeAvatar(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Profile image file is required.");
        }
        if (file.getSize() > MAX_AVATAR_SIZE_BYTES) {
            throw new IllegalArgumentException("Profile image exceeds the maximum allowed size of 2 MB.");
        }

        String rawFilename = file.getOriginalFilename();
        if (rawFilename == null || rawFilename.isBlank()) {
            throw new IllegalArgumentException("Uploaded image must have a valid filename (.jpg, .png, or .webp).");
        }

        String cleanedName = StringUtils.cleanPath(rawFilename);
        if (cleanedName.contains("..") || cleanedName.contains("/") || cleanedName.contains("\\")) {
            throw new IllegalArgumentException("Invalid filename detected in uploaded image.");
        }

        String lowerName = cleanedName.toLowerCase(Locale.ROOT);
        String matchedExt = ALLOWED_AVATAR_EXTENSIONS.stream()
                .filter(lowerName::endsWith)
                .findFirst()
                .orElse(null);
        if (matchedExt == null) {
            throw new IllegalArgumentException("Only JPG, PNG, and WebP images are accepted.");
        }

        String contentType = file.getContentType();
        if (contentType != null && !contentType.isBlank()) {
            String normalizedType = contentType.trim().toLowerCase(Locale.ROOT);
            if (!ALLOWED_AVATAR_CONTENT_TYPES.contains(normalizedType)) {
                throw new IllegalArgumentException("Unsupported image type '" + contentType + "'. Please upload JPG, PNG, or WebP.");
            }
        }

        verifyImageMagicBytes(file);

        String normalizedExt = ".jpeg".equals(matchedExt) ? ".jpg" : matchedExt;
        String safeFilename = UUID.randomUUID() + normalizedExt;
        try {
            Files.createDirectories(avatarsDir);
            Path target = avatarsDir.resolve(safeFilename).normalize();
            if (!target.startsWith(avatarsDir)) {
                throw new IllegalArgumentException("Invalid storage path for uploaded avatar.");
            }
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }
            return "/uploads/avatars/" + safeFilename;
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to store uploaded profile image.", ex);
        }
    }

    private void verifyImageMagicBytes(MultipartFile file) {
        try (InputStream in = file.getInputStream()) {
            byte[] header = in.readNBytes(12);
            boolean isJpeg = header.length >= 3
                    && header[0] == (byte) 0xFF
                    && header[1] == (byte) 0xD8
                    && header[2] == (byte) 0xFF;
            boolean isPng = header.length >= 8
                    && header[0] == (byte) 0x89
                    && header[1] == (byte) 0x50
                    && header[2] == (byte) 0x4E
                    && header[3] == (byte) 0x47
                    && header[4] == (byte) 0x0D
                    && header[5] == (byte) 0x0A
                    && header[6] == (byte) 0x1A
                    && header[7] == (byte) 0x0A;
            boolean isWebp = header.length >= 12
                    && header[0] == 0x52 && header[1] == 0x49 && header[2] == 0x46 && header[3] == 0x46
                    && header[8] == 0x57 && header[9] == 0x45 && header[10] == 0x42 && header[11] == 0x50;
            if (!isJpeg && !isPng && !isWebp) {
                throw new IllegalArgumentException("Uploaded file is not a valid JPG, PNG, or WebP image.");
            }
        } catch (IOException ex) {
            throw new IllegalArgumentException("Unable to inspect uploaded image file.");
        }
    }
}
