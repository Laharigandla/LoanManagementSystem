package com.lms.loan.dto.request;

import jakarta.validation.constraints.*;

import lombok.Data;

//resolved1
@Data
public class CustomerCreateRequest {

    @NotBlank(message = "Customer name must not be blank")
    @Size(min = 2, max = 50)
    private String name;

    @NotBlank(message = "Email must not be blank")
    @Email(message = "Invalid email format")
    private String email;

    @NotBlank(message = "Phone number must not be blank")
    @Pattern(
            regexp = "^[6-9]\\d{9}$",
            message = "Invalid Indian phone number"
    )
    private String phone;
}
