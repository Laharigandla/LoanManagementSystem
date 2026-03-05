package com.lms.loan.dto.response;

import java.time.Instant;

import com.lms.loan.enum_.CustomerStatus;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
//resolved1
public class CustomerResponse {

    private String customerId;
    private String name;
    private String email;
    private String phone;
    private String address;
    private CustomerStatus status;
    private Instant createdAt;
}
