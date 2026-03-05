package com.lms.loan.entity;

import java.time.Instant;

import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;

import lombok.Data;

/**
 * Base entity with comprehensive audit trail
 * All entities should extend this to automatically track who did what and when
 */
@Data
public abstract class Auditable {

    @CreatedDate
    private Instant createdAt;

    @CreatedBy
    private String createdBy;

    @LastModifiedDate
    private Instant updatedAt;

    @LastModifiedBy
    private String updatedBy;

    // Optional: IP address of the user who created/updated
    private String createdFromIp;
    private String updatedFromIp;

    // Optional: User agent (browser/app info)
    private String createdFromUserAgent;
    private String updatedFromUserAgent;
}