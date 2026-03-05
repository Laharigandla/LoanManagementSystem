package com.lms.loan.entity;

import java.time.Instant;
import java.time.LocalDateTime;

import com.lms.loan.enum_.Role;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import com.lms.loan.enum_.CustomerStatus;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import lombok.*;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Document(collection = "customers")
//resolved1
public class Customer {

    @Id
    private String customerId; //  MongoDB ObjectId as String

    @NotBlank(message = "Customer name must not be blank")
    @Size(min = 2, max = 50, message = "Customer name must be between 2 and 50 characters")
    private String name;

    @NotBlank(message = "Email must not be blank")
    @Email(message = "Invalid email format")
    @Indexed(unique = true) //  Ensure uniqueness at DB level
    private String email;

    @NotBlank(message = "Phone number must not be blank")
    @Pattern(
            regexp = "^[6-9]\\d{9}$",
            message = "Invalid Indian phone number"
    )
    private String phone;

    @NotNull(message = "Customer status must not be null")
    private CustomerStatus status;

    @NotNull(message = "CreatedAt must not be null")
    private Instant createdAt;

    private Instant updatedAt; // Added for audit

    private String password; // BCrypt hashed

    private String phoneNumber;
    private String address;

    // Security Fields
    @Builder.Default
    private Role role = Role.CUSTOMER;

    @Builder.Default
    private boolean accountLocked = false;
    private LocalDateTime lockUntil;

    @Builder.Default
    private boolean twoFactorEnabled = false;

    private LocalDateTime lastLoginAt;

}
