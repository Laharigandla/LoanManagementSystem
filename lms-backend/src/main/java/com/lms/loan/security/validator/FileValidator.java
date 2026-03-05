package com.lms.loan.security.validator;


import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.util.Arrays;
import java.util.List;

@Component
public class FileValidator {

    @Value("${file.max-size}")
    private long maxFileSize;

    @Value("${file.allowed-types}")
    private String allowedTypes;

    private static final List<String> ALLOWED_EXTENSIONS = Arrays.asList("pdf", "png", "jpg", "jpeg");

    public boolean isValidFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return false;
        }

        // Check file size
        if (file.getSize() > maxFileSize) {
            return false;
        }

        // Check MIME type
        String contentType = file.getContentType();
        if (contentType == null || !isAllowedContentType(contentType)) {
            return false;
        }

        // Check file extension
        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null) {
            return false;
        }

        String extension = getFileExtension(originalFilename).toLowerCase();
        return ALLOWED_EXTENSIONS.contains(extension);
    }

    private boolean isAllowedContentType(String contentType) {
        String[] allowed = allowedTypes.split(",");
        return Arrays.stream(allowed)
                .map(String::trim)
                .anyMatch(t -> t.equalsIgnoreCase(contentType));
    }

    private String getFileExtension(String filename) {
        int lastDotIndex = filename.lastIndexOf('.');
        return (lastDotIndex == -1) ? "" : filename.substring(lastDotIndex + 1);
    }

    public String getValidationMessage() {
        return "File must be PDF, PNG, or JPG/JPEG format and less than 5MB";
    }
}
