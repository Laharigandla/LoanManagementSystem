package com.lms.loan.dto.request;


import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;

@Data
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class VehicleLoanApplicationRequest {

    private String customerId;

    @NotNull
    @DecimalMin(value = "50000.00", message = "Minimum vehicle loan amount is 50,000")
    private BigDecimal requestedAmount;

    @NotNull
    @Min(value = 12)
    @Max(value = 84)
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
    private String vehicleType;

    @NotBlank
    private String manufacturer;

    @NotBlank
    private String model;

    @NotNull
    @DecimalMin(value = "50000.00")
    private BigDecimal exShowroomPrice;

    @NotNull
    @DecimalMin(value = "50000.00")
    private BigDecimal onRoadPrice;

    @NotNull
    @DecimalMin(value = "0.00")
    private BigDecimal downPayment;

    @NotBlank
    private String dealerName;

    @Size(max = 500)
    private String purposeDescription;
}

