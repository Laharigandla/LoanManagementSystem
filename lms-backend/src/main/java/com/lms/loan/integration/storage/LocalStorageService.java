package com.lms.loan.integration.storage;

import com.lms.loan.constant.DocumentConstants;
import com.lms.loan.exception.DocumentUploadException;
import com.lms.loan.util.FileUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

@Service
@Slf4j
public class LocalStorageService {

    @Value("${document.storage.base-path:secure-documents}")
    private String basePath;

    /**
     * Upload file to local storage
     * Structure: base-path/{customerId}/{folder}/{year}/{month}/{filename}
     */
    public String uploadFile(MultipartFile file, String customerId, String folder) {
        try {
            // Sanitize inputs
            String sanitizedCustomerId = FileUtil.sanitizeFilename(customerId);
            String sanitizedFolder = FileUtil.sanitizeFilename(folder);

            // Create directory structure
            String datePath = LocalDate.now().format(
                    DateTimeFormatter.ofPattern("yyyy/MM"));

            String directoryPath = String.format("%s/%s/%s/%s",
                    basePath, sanitizedCustomerId, sanitizedFolder, datePath);

            FileUtil.createDirectoryIfNotExists(directoryPath);

            // Generate unique filename
            String originalFilename = file.getOriginalFilename();
            String sanitizedOriginal = FileUtil.sanitizeFilename(originalFilename);
            String uniqueFileName = FileUtil.generateUniqueFileName(sanitizedOriginal);

            // Full file path
            String filePath = directoryPath + "/" + uniqueFileName;

            // Validate path (security check)
            FileUtil.validatePath(filePath);

            Path targetPath = Paths.get(filePath);

            // Copy file
            Files.copy(file.getInputStream(), targetPath,
                    StandardCopyOption.REPLACE_EXISTING);

            log.info("File uploaded successfully: {}", filePath);

            // Return relative path (not absolute for security)
            return filePath.replace(basePath + "/", "");

        } catch (IOException e) {
            log.error("Failed to upload file", e);
            throw new DocumentUploadException(
                    "Failed to upload file: " + e.getMessage(), e);
        }
    }

    /**
     * Download file from local storage
     */
    public InputStream downloadFile(String relativePath) {
        try {
            // Construct full path
            String fullPath = basePath + "/" + relativePath;

            // Validate path (security check)
            FileUtil.validatePath(fullPath);

            Path path = Paths.get(fullPath);

            if (!Files.exists(path)) {
                throw new DocumentUploadException("File not found: " + relativePath);
            }

            return Files.newInputStream(path);

        } catch (IOException e) {
            log.error("Failed to download file: {}", relativePath, e);
            throw new DocumentUploadException(
                    "Failed to download file: " + e.getMessage(), e);
        }
    }

    /**
     * Delete file from local storage
     */
    public boolean deleteFile(String relativePath) {
        try {
            String fullPath = basePath + "/" + relativePath;

            // Validate path (security check)
            FileUtil.validatePath(fullPath);

            return FileUtil.deleteFile(fullPath);

        } catch (Exception e) {
            log.error("Failed to delete file: {}", relativePath, e);
            return false;
        }
    }

    /**
     * Check if file exists
     */
    public boolean fileExists(String relativePath) {
        try {
            String fullPath = basePath + "/" + relativePath;
            FileUtil.validatePath(fullPath);
            return Files.exists(Paths.get(fullPath));
        } catch (Exception e) {
            log.error("Failed to check file existence: {}", relativePath, e);
            return false;
        }
    }

    /**
     * Get file size
     */
    public long getFileSize(String relativePath) {
        try {
            String fullPath = basePath + "/" + relativePath;
            FileUtil.validatePath(fullPath);
            Path path = Paths.get(fullPath);

            if (!Files.exists(path)) {
                return 0;
            }

            return Files.size(path);

        } catch (IOException e) {
            log.error("Failed to get file size: {}", relativePath, e);
            return 0;
        }
    }
}