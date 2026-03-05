package com.lms.loan.dto.request;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class IdempotencyMetaRequest {

    private String idempotencyKey;
    private String requestHash;
    private String path;
    private String httpMethod;
}
