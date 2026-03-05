package com.lms.loan.controller;

import com.lms.loan.dto.request.HomeLoanApplicationRequest;
import com.lms.loan.dto.request.PersonalLoanApplicationRequest;
import com.lms.loan.dto.request.VehicleLoanApplicationRequest;
import com.lms.loan.dto.response.ApiResponse;
import com.lms.loan.dto.response.ApplicationResponse;
import com.lms.loan.service.LoanFormApplicationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/applications")
@RequiredArgsConstructor
public class LoanFormApplicationController {

    private final LoanFormApplicationService loanFormApplicationService;

    @PostMapping("/home")
    @PreAuthorize("hasAnyRole('CUSTOMER','ADMIN')")
    public ApiResponse<ApplicationResponse> applyHome(@Valid @RequestBody HomeLoanApplicationRequest request) {
        AuthCtx auth = getAuthContext();
        ApplicationResponse response = loanFormApplicationService.applyHomeLoan(request, auth.actorId(), auth.admin());
        return ApiResponse.success(response, "Home loan application submitted");
    }

    @PostMapping("/personal")
    @PreAuthorize("hasAnyRole('CUSTOMER','ADMIN')")
    public ApiResponse<ApplicationResponse> applyPersonal(@Valid @RequestBody PersonalLoanApplicationRequest request) {
        AuthCtx auth = getAuthContext();
        ApplicationResponse response = loanFormApplicationService.applyPersonalLoan(request, auth.actorId(), auth.admin());
        return ApiResponse.success(response, "Personal loan application submitted");
    }

    @PostMapping("/vehicle")
    @PreAuthorize("hasAnyRole('CUSTOMER','ADMIN')")
    public ApiResponse<ApplicationResponse> applyVehicle(@Valid @RequestBody VehicleLoanApplicationRequest request) {
        AuthCtx auth = getAuthContext();
        ApplicationResponse response = loanFormApplicationService.applyVehicleLoan(request, auth.actorId(), auth.admin());
        return ApiResponse.success(response, "Vehicle loan application submitted");
    }

    private AuthCtx getAuthContext() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("Authentication required");
        }
        String actor = authentication.getName();
        if (actor == null || actor.isBlank() || "anonymousUser".equalsIgnoreCase(actor)) {
            throw new AccessDeniedException("Invalid authentication principal");
        }
        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        return new AuthCtx(actor, isAdmin);
    }

    private static class AuthCtx {

        private final String actorId;
        private final boolean admin;

        private AuthCtx(String actorId, boolean admin) {
            this.actorId = actorId;
            this.admin = admin;
        }

        public String actorId() {
            return actorId;
        }

        public boolean admin() {
            return admin;
        }
    }
}
