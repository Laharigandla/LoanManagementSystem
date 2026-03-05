package com.lms.loan.dto.request;

import com.lms.loan.enum_.KycDocumentType;

import com.lms.loan.enum_.KycStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import lombok.Data;

@Data
//resolved1
public class KycCreateRequest {

    @NotBlank(message = "Customer ID must not be blank")
    private String customerId;

    @NotNull(message = "Document type must not be null")
    private KycDocumentType documentType;

    @NotBlank(message = "Document number must not be blank")
    @Size(min = 4, max = 30, message = "Document number length is invalid")
    private String documentNumber;

    private KycStatus status;
}
