package com.lms.loan.controller;


import com.lms.loan.audit.AuditRequestContext;
import com.lms.loan.constant.AuditConstants;
import com.lms.loan.security.validator.FileValidator;
import com.lms.loan.service.AuditService;
import com.lms.loan.util.DeviceInfoUtil;
import com.lms.loan.util.IpAddressUtil;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/files")
public class FileUploadController {

    @Value("${file.upload.dir}")
    private String uploadDir;

    @Autowired
    private FileValidator fileValidator;

    @Autowired
    private AuditService auditService;

    @Autowired
    private IpAddressUtil ipAddressUtil;

    @Autowired
    private DeviceInfoUtil deviceInfoUtil;

    @PostMapping("/upload")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
    public ResponseEntity<?> uploadFile(@RequestParam("file") MultipartFile file,
                                        @RequestParam("type") String fileType,
                                        HttpServletRequest request) {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            String customerId = auth.getName();
            String role = resolveRole(auth);

            // Validate file
            if (!fileValidator.isValidFile(file)) {
                Map<String, String> error = new HashMap<>();
                error.put("message", fileValidator.getValidationMessage());
                return ResponseEntity.badRequest().body(error);
            }

            // Create upload directory if not exists
            File uploadDirectory = new File(uploadDir);
            if (!uploadDirectory.exists()) {
                uploadDirectory.mkdirs();
            }

            // Generate secure filename
            String originalFilename = file.getOriginalFilename();
            String extension = getSafeExtension(originalFilename);
            String newFilename = UUID.randomUUID() + extension;

            // Save file under user-scoped folder in secure directory
            Path customerDir = Paths.get(uploadDir, customerId).normalize();
            Files.createDirectories(customerDir);
            Path filePath = customerDir.resolve(newFilename).normalize();
            if (!filePath.startsWith(customerDir)) {
                throw new IllegalArgumentException("Invalid file path");
            }
            Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

            // Audit log
            auditService.logAction(
                    customerId,
                    role,
                    "FILE_UPLOADED",
                    AuditConstants.ENTITY_FILE,
                    newFilename,
                    "File uploaded: " + fileType,
                    ipAddressUtil.getClientIp(request),
                    deviceInfoUtil.getDeviceInfo(request),
                    AuditRequestContext.getRequestId(),
                    AuditRequestContext.getSessionId()
            );

            Map<String, String> response = new HashMap<>();
            response.put("fileId", newFilename);
            response.put("originalName", originalFilename);
            response.put("fileType", fileType);
            response.put("message", "File uploaded successfully");

            return ResponseEntity.ok(response);

        } catch (IOException e) {
            Map<String, String> error = new HashMap<>();
            error.put("message", "Failed to upload file: " + e.getMessage());
            return ResponseEntity.internalServerError().body(error);
        }
    }

    private String getSafeExtension(String originalFilename) {
        int dotIndex = originalFilename.lastIndexOf('.');
        if (dotIndex < 0 || dotIndex == originalFilename.length() - 1) {
            return "";
        }
        String ext = originalFilename.substring(dotIndex + 1).toLowerCase();
        return switch (ext) {
            case "pdf", "png", "jpg", "jpeg" -> "." + ext;
            default -> "";
        };
    }

    private String resolveRole(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return AuditConstants.ROLE_ANONYMOUS;
        }
        for (GrantedAuthority authority : authentication.getAuthorities()) {
            String value = authority.getAuthority();
            if (value != null && value.startsWith("ROLE_")) {
                return value.substring("ROLE_".length());
            }
        }
        return AuditConstants.ROLE_SYSTEM;
    }
}
