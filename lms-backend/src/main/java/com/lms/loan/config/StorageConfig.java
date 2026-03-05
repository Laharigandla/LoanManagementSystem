package com.lms.loan.config;

import com.lms.loan.constant.DocumentConstants;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@Configuration
@Slf4j
public class StorageConfig {

    @Value("${document.storage.base-path:secure-documents}")
    private String basePath;

    @PostConstruct
    public void init() {
        try {
            // Create base directory if it doesn't exist
            Path path = Paths.get(basePath);
            if (!Files.exists(path)) {
                Files.createDirectories(path);
                log.info("Created base storage directory: {}", basePath);
            } else {
                log.info("Base storage directory exists: {}", basePath);
            }

            // Set directory permissions (Unix/Linux only)
            if (!System.getProperty("os.name").toLowerCase().contains("win")) {
                try {
                    Runtime.getRuntime().exec("chmod 700 " + basePath);
                    log.info("Set directory permissions to 700");
                } catch (IOException e) {
                    log.warn("Could not set directory permissions: {}", e.getMessage());
                }
            }

        } catch (IOException e) {
            log.error("Failed to initialize storage directory", e);
            throw new RuntimeException("Storage initialization failed", e);
        }
    }
}