package com.lms.loan.dto.response;

import com.lms.loan.entity.AuditLog;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuditSearchResponse {

    private PageResponse<AuditLog> logs;
    private Map<String, Long> countByRole;
    private Map<String, Long> countByActor;
    private Map<String, Long> countByApi;
    private Map<String, Long> countByAction;
}
