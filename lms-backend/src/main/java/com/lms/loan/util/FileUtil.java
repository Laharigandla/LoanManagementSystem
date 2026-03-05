package com.lms.loan.util;

import com.lms.loan.constant.DocumentConstants;
import com.lms.loan.exception.InvalidDocumentException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.UUID;

@Slf4j
public final class FileUtil {

    private FileUtil() {
        throw new UnsupportedOperationException("Utility class");
    }

    /**
     * Generate unique filename with UUID
     */
    public static String generateUniqueFileName(String originalFileName) {
        String extension = getFileExtension(originalFileName);
        String uuid = UUID.randomUUID().toString();
        return uuid + extension;
    }

    /**
     * Get file extension
     */
    public static String getFileExtension(String fileName) {
        if (fileName == null || fileName.isEmpty()) {
            return "";
        }

        int lastDotIndex = fileName.lastIndexOf('.');
        if (lastDotIndex == -1) {
            return "";
        }

        return fileName.substring(lastDotIndex).toLowerCase();
    }

    /**
     * Validate file extension
     */
    public static boolean isValidExtension(String fileName) {
        String extension = getFileExtension(fileName);
        return DocumentConstants.ALLOWED_EXTENSIONS.contains(extension);
    }

    /**
     * Validate MIME type
     */
    public static boolean isValidMimeType(String mimeType) {
        return DocumentConstants.ALLOWED_DOCUMENT_TYPES.contains(mimeType);
    }

    /**
     * Format file size to human-readable format
     */
    public static String formatFileSize(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        } else if (bytes < 1024 * 1024) {
            return String.format("%.2f KB", bytes / 1024.0);
        } else {
            return String.format("%.2f MB", bytes / (1024.0 * 1024.0));
        }
    }

    /**
     * Create directory if not exists
     */
    public static void createDirectoryIfNotExists(String directoryPath) throws IOException {
        Path path = Paths.get(directoryPath);
        if (!Files.exists(path)) {
            Files.createDirectories(path);
            log.info("✅ Created directory: {}", directoryPath);
        }
    }

    /**
     * Delete file securely
     */
    public static boolean deleteFile(String filePath) {
        try {
            Path path = Paths.get(filePath);
            if (Files.exists(path)) {
                Files.delete(path);
                log.info("✅ Deleted file: {}", filePath);
                return true;
            }
            return false;
        } catch (IOException e) {
            log.error("❌ Failed to delete file: {}", filePath, e);
            return false;
        }
    }

    /**
     * Validate file
     */
    public static void validateFile(MultipartFile file, long maxSize) {
        if (file == null || file.isEmpty()) {
            throw new InvalidDocumentException(DocumentConstants.ERROR_FILE_EMPTY);
        }

        if (file.getSize() > maxSize) {
            throw new InvalidDocumentException(
                    DocumentConstants.ERROR_FILE_TOO_LARGE + formatFileSize(maxSize)
            );
        }

        String fileName = file.getOriginalFilename();
        if (!isValidExtension(fileName)) {
            throw new InvalidDocumentException(
                    DocumentConstants.ERROR_INVALID_FILE_TYPE +
                            DocumentConstants.ALLOWED_EXTENSIONS
            );
        }

        String mimeType = file.getContentType();
        if (!isValidMimeType(mimeType)) {
            throw new InvalidDocumentException(
                    DocumentConstants.ERROR_INVALID_FILE_TYPE +
                            DocumentConstants.ALLOWED_DOCUMENT_TYPES
            );
        }
    }

    /**
     * Calculate SHA-256 checksum of file
     */
    public static String calculateChecksum(InputStream inputStream) throws IOException {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[8192];
            int bytesRead;

            while ((bytesRead = inputStream.read(buffer)) != -1) {
                digest.update(buffer, 0, bytesRead);
            }

            byte[] hashBytes = digest.digest();
            return HexFormat.of().formatHex(hashBytes);

        } catch (NoSuchAlgorithmException e) {
            log.error("❌ SHA-256 algorithm not available", e);
            throw new IOException("Checksum calculation failed", e);
        }
    }

    /**
     * Sanitize filename to prevent directory traversal attacks
     */
    public static String sanitizeFilename(String filename) {
        if (filename == null || filename.isEmpty()) {
            throw new InvalidDocumentException("Filename cannot be empty");
        }

        // Remove path separators and dangerous characters
        String sanitized = filename.replaceAll("[^a-zA-Z0-9._-]", "_");

        // Check for forbidden sequences
        for (String forbidden : DocumentConstants.FORBIDDEN_PATH_SEQUENCES) {
            if (sanitized.contains(forbidden)) {
                throw new InvalidDocumentException(
                        DocumentConstants.ERROR_INVALID_PATH + ": " + forbidden);
            }
        }

        // Limit length
        if (sanitized.length() > DocumentConstants.MAX_PATH_LENGTH) {
            throw new InvalidDocumentException("Filename too long");
        }

        return sanitized;
    }

    /**
     * Validate path to prevent directory traversal
     */
    public static void validatePath(String path) {
        if (path == null || path.isEmpty()) {
            throw new InvalidDocumentException("Path cannot be empty");
        }

        // Check for forbidden sequences
        for (String forbidden : DocumentConstants.FORBIDDEN_PATH_SEQUENCES) {
            if (path.contains(forbidden)) {
                throw new InvalidDocumentException(
                        DocumentConstants.ERROR_INVALID_PATH + ": Contains " + forbidden);
            }
        }

        // Ensure path is within allowed base directory
        Path normalizedPath = Paths.get(path).normalize();
        Path basePath = Paths.get(DocumentConstants.BASE_UPLOAD_DIR).normalize();

        if (!normalizedPath.startsWith(basePath)) {
            throw new InvalidDocumentException(
                    DocumentConstants.ERROR_INVALID_PATH + ": Outside base directory");
        }
    }
}