package com.lms.loan.service;

import com.lms.loan.constant.IdempotencyConstants;
import com.lms.loan.dto.request.IdempotencyMetaRequest;
import com.lms.loan.dto.response.IdempotencyCachedResponse;
import com.lms.loan.entity.IdempotencyRecord;
import com.lms.loan.exception.IdempotencyKeyMismatchException;
import com.lms.loan.repository.IdempotencyRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class IdempotencyServiceImpl implements IdempotencyService {

    private final IdempotencyRepository repository;

    @Override
    public Optional<IdempotencyCachedResponse> checkRequest(
            IdempotencyMetaRequest request) {

        Optional<IdempotencyRecord> recordOpt =
                repository.findByIdempotencyKey(request.getIdempotencyKey());

        if (recordOpt.isEmpty()) {
            return Optional.empty();
        }

        IdempotencyRecord record = recordOpt.get();

        if (!record.getRequestHash().equals(request.getRequestHash())) {
            throw new IdempotencyKeyMismatchException(
                    "Same Idempotency-Key used with different request body");
        }

        return Optional.of(
                new IdempotencyCachedResponse(
                        record.getHttpStatus(),
                        record.getResponseBody()
                )
        );
    }

    @Override
    public void saveResponse(
            String idempotencyKey,
            String requestHash,
            int httpStatus,
            String responseBody) {

        IdempotencyRecord record = new IdempotencyRecord();
        record.setIdempotencyKey(idempotencyKey);
        record.setRequestHash(requestHash);
        record.setHttpStatus(httpStatus);
        record.setResponseBody(responseBody);
        record.setCreatedAt(Instant.now());
        record.setExpiresAt(
                Instant.now().plus(
                        IdempotencyConstants.DEFAULT_TTL_HOURS,
                        ChronoUnit.HOURS
                )
        );

        repository.save(record);
    }
}
