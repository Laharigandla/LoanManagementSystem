package com.lms.loan.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class IdempotencyCachedResponse {

    private int httpStatus;
    private String responseBody;
}
