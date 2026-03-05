package com.lms.loan.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.lms.loan.dto.request.IdempotencyMetaRequest;
import com.lms.loan.entity.IdempotencyRecord;
import com.lms.loan.exception.IdempotencyKeyMismatchException;
import com.lms.loan.repository.IdempotencyRepository;

@ExtendWith(MockitoExtension.class)
class IdempotencyServiceImplTest {

    @Mock
    private IdempotencyRepository repository;

    @InjectMocks
    private IdempotencyServiceImpl service;

    @Test
    void checkRequest_match_returnsCachedResponse() {
        IdempotencyMetaRequest request = new IdempotencyMetaRequest();
        request.setIdempotencyKey("KEY1");
        request.setRequestHash("H1");

        IdempotencyRecord record = new IdempotencyRecord();
        record.setIdempotencyKey("KEY1");
        record.setRequestHash("H1");
        record.setHttpStatus(201);
        record.setResponseBody("{\"ok\":true}");

        when(repository.findByIdempotencyKey("KEY1")).thenReturn(Optional.of(record));

        var cached = service.checkRequest(request);

        assertTrue(cached.isPresent());
        assertEquals(201, cached.get().getHttpStatus());
    }

    @Test
    void checkRequest_hashMismatch_throwsException() {
        IdempotencyMetaRequest request = new IdempotencyMetaRequest();
        request.setIdempotencyKey("KEY1");
        request.setRequestHash("H2");

        IdempotencyRecord record = new IdempotencyRecord();
        record.setIdempotencyKey("KEY1");
        record.setRequestHash("H1");

        when(repository.findByIdempotencyKey("KEY1")).thenReturn(Optional.of(record));

        assertThrows(IdempotencyKeyMismatchException.class, () -> service.checkRequest(request));
    }

    @Test
    void saveResponse_persistsRecord() {
        service.saveResponse("KEY1", "H1", 200, "{\"ok\":true}");
        verify(repository).save(any(IdempotencyRecord.class));
    }
}
