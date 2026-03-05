package com.lms.loan.dto.request;

import java.math.BigDecimal;

import com.lms.loan.enum_.LoanPurpose;

import jakarta.validation.constraints.*;
import lombok.*;

import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Data
//resolved1
public class ApplicationCreateRequest {

    // 🔥 FIXED: Changed from Long to String
    @NotBlank(message = "Customer ID is required")
    private String customerId; // ✅ Now matches Customer.customerId

    @NotBlank(message = "Customer name is required")
    @Size(min = 2, max = 50)
    private String customerName;

    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    private String customerEmail;

    @NotBlank(message = "Phone is required")
    @Pattern(regexp = "^[6-9]\\d{9}$", message = "Invalid Indian phone number")
    private String customerPhone;

    @NotNull(message = "Requested amount is required")
    @DecimalMin(value = "10000.00", message = "Minimum loan amount is ₹10,000")
    @DecimalMax(value = "10000000.00", message = "Maximum loan amount is ₹1,00,00,000")
    private BigDecimal requestedAmount;

    @NotNull(message = "Tenure is required")
    @Min(value = 6, message = "Minimum tenure is 6 months")
    @Max(value = 360, message = "Maximum tenure is 360 months (30 years)")
    private Integer requestedTenure;

    @NotNull(message = "Loan purpose is required")
    private LoanPurpose purpose;

    @Size(max = 500, message = "Purpose description cannot exceed 500 characters")
    private String purposeDescription;

    @NotNull(message = "Monthly income is required")
    @DecimalMin(value = "10000.00", message = "Minimum monthly income is ₹10,000")
    private BigDecimal monthlyIncome;

    @NotBlank(message = "Employment type is required")
    private String employmentType; // SALARIED, SELF_EMPLOYED, BUSINESS

    @NotBlank(message = "Employer name is required")
    private String employerName;

    @Min(value = 300, message = "Credit score must be between 300-900")
    @Max(value = 900, message = "Credit score must be between 300-900")
    private Integer creditScore;

    @NotBlank(message = "Account holder name is required")
    @Size(min = 2, max = 100, message = "Account holder name must be between 2 and 100 characters")
    private String accountHolderName;

    @NotBlank(message = "Account number is required")
    @Pattern(regexp = "^[0-9]{9,18}$", message = "Account number must be 9 to 18 digits")
    private String accountNumber;

    @NotBlank(message = "IFSC code is required")
    @Pattern(regexp = "^[A-Z]{4}0[A-Z0-9]{6}$", message = "Invalid IFSC code format")
    private String ifscCode;

    @NotBlank(message = "Bank name is required")
    @Size(min = 2, max = 120, message = "Bank name must be between 2 and 120 characters")
    private String bankName;

    @NotBlank(message = "Branch name is required")
    @Size(min = 2, max = 120, message = "Branch name must be between 2 and 120 characters")
    private String branchName;

    private Map<String, Object> productDetails;
    public Map<String, Object> getProductDetails() {
        return productDetails;
    }

    public void setProductDetails(Map<String, Object> productDetails) {
        this.productDetails = productDetails;
    }


}
