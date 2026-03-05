package com.lms.loan.dto.request;

import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;

@Data
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HomeLoanApplicationRequest {

    /**
     * Optional for ADMIN users. When the authenticated actor is a customer,
     * the request will automatically bind to the caller.
     */
    private String customerId;

    @NotNull
    @DecimalMin(value = "100000.00", message = "Minimum home loan amount is 1,00,000")
    private BigDecimal requestedAmount;

    @NotNull
    @Min(value = 12)
    @Max(value = 360)
    private Integer requestedTenure;

    @NotNull
    @DecimalMin(value = "10000.00")
    private BigDecimal monthlyIncome;

    @NotBlank
    private String employmentType;

    @NotBlank
    private String employerName;

    @NotNull
    @Min(300)
    @Max(900)
    private Integer creditScore;

    @NotBlank
    @Size(min = 2, max = 100)
    private String accountHolderName;

    @NotBlank
    @Pattern(regexp = "^[0-9]{9,18}$")
    private String accountNumber;

    @NotBlank
    @Pattern(regexp = "^[A-Z]{4}0[A-Z0-9]{6}$")
    private String ifscCode;

    @NotBlank
    @Size(min = 2, max = 120)
    private String bankName;

    @NotBlank
    @Size(min = 2, max = 120)
    private String branchName;

    @NotBlank
    private String propertyType;

    @NotBlank
    private String propertyCity;

    @NotNull
    @DecimalMin(value = "100000.00")
    private BigDecimal propertyValue;

    @NotNull
    @DecimalMin(value = "0.00")
    private BigDecimal downPayment;

    @Size(max = 500)
    private String purposeDescription;
}
