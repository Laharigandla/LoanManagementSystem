    package com.lms.loan.dto.request;

    import com.lms.loan.enum_.KycStatus;
    import jakarta.validation.constraints.NotNull;
    import lombok.Data;
    //resolved1
    @Data
    public class KycStatusUpdateRequest {

        @NotNull(message = "KYC status must not be null")
        private KycStatus status;
    }
