package com.lms.loan.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import com.lms.loan.enum_.ApplicationStatus;
import com.lms.loan.enum_.LoanPurpose;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Document(collection = "applications")
@CompoundIndexes({
        @CompoundIndex(name = "customer_status_idx", def = "{'customerId': 1, 'status': 1}")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
//resolved1
public class Application {

    @Id
    private String id;

    @NotBlank(message = "Customer ID is required")
    @Indexed
    private String customerId;

    // Denormalized customer data (for quick access and reporting)
    @NotBlank(message = "Customer name is required")
    private String customerName;

    @NotBlank(message = "Customer email is required")
    @Email(message = "Invalid email format")
    private String customerEmail;

    @NotBlank(message = "Customer phone is required")
    private String customerPhone;

    // Loan request details
    @NotNull(message = "Requested amount is required")
    @DecimalMin(value = "10000.00", message = "Minimum loan amount is ₹10,000")
    @DecimalMax(value = "10000000.00", message = "Maximum loan amount is ₹1,00,00,000")
    private BigDecimal requestedAmount;

    @NotNull(message = "Requested tenure is required")
    @Min(value = 6, message = "Minimum tenure is 6 months")
    @Max(value = 360, message = "Maximum tenure is 360 months")
    private Integer requestedTenure;

    @NotNull(message = "Loan purpose is required")
    private LoanPurpose purpose;

    @Size(max = 500, message = "Purpose description cannot exceed 500 characters")
    private String purposeDescription;

    // Financial details
    @NotNull(message = "Monthly income is required")
    @DecimalMin(value = "10000.00", message = "Minimum monthly income is ₹10,000")
    private BigDecimal monthlyIncome;

    @NotBlank(message = "Employment type is required")
    private String employmentType;

    @NotBlank(message = "Employer name is required")
    private String employerName;

    @Min(value = 300, message = "Credit score must be between 300-900")
    @Max(value = 900, message = "Credit score must be between 300-900")
    private Integer creditScore;

    @NotBlank(message = "Account holder name is required")
    private String accountHolderName;

    @NotBlank(message = "Account number is required")
    @Pattern(regexp = "^[0-9]{9,18}$", message = "Invalid account number")
    private String accountNumber;

    @NotBlank(message = "IFSC code is required")
    @Pattern(regexp = "^[A-Z]{4}0[A-Z0-9]{6}$", message = "Invalid IFSC code format")
    private String ifscCode;

    @NotBlank(message = "Bank name is required")
    private String bankName;

    @NotBlank(message = "Branch name is required")
    private String branchName;

    // Status tracking
    @NotNull(message = "Application status is required")
    @Indexed
    private ApplicationStatus status;

    private String remarks;
    private String rejectionReason;

    // Dates
    @Indexed
    private LocalDate appliedDate;
    private LocalDate reviewedDate;
    private LocalDate approvedDate;

    // Approval details
    private BigDecimal approvedAmount;
    private Integer approvedTenure;
    private BigDecimal approvedInterestRate;

    // Link to Loan (set when approved)
    private String loanId;

    // Audit fields
    private String createdBy;

    @CreatedDate
    private LocalDateTime createdAt;

    @LastModifiedDate
    private LocalDateTime updatedAt;

    private String updatedBy;
    private String reviewedBy;

    private Map<String, Object> productDetails;
}
