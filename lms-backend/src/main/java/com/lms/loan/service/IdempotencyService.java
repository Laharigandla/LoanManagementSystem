package com.lms.loan.service;

import com.lms.loan.dto.request.IdempotencyMetaRequest;
import com.lms.loan.dto.response.IdempotencyCachedResponse;

import java.util.Optional;

public interface IdempotencyService {

    Optional<IdempotencyCachedResponse> checkRequest(IdempotencyMetaRequest request);

    void saveResponse(
            String idempotencyKey,
            String requestHash,
            int httpStatus,
            String responseBody
    );
}
