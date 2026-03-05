package com.lms.loan.integration.storage;

import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;

public interface DocumentStorageService {

    /**
     * Upload file and return storage path
     */
    String uploadFile(MultipartFile file, String customerId, String folder);

    /**
     * Download file as stream
     */
    InputStream downloadFile(String filePath);

    /**
     * Delete file
     */
    boolean deleteFile(String filePath);

    /**
     * Get file URL (signed URL for S3, local path for local storage)
     */
    String getFileUrl(String filePath);

    /**
     * Check if file exists
     */
    boolean fileExists(String filePath);

    /**
     * Get storage type
     */
    String getStorageType();
}