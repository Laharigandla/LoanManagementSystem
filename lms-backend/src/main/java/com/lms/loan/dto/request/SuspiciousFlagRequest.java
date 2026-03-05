package com.lms.loan.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class SuspiciousFlagRequest {
    @NotBlank
    private String reason;
}
