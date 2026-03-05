package com.lms.loan.service;

import com.lms.loan.dto.request.ApplicationCreateRequest;
import com.lms.loan.dto.request.HomeLoanApplicationRequest;
import com.lms.loan.dto.request.PersonalLoanApplicationRequest;
import com.lms.loan.dto.request.VehicleLoanApplicationRequest;
import com.lms.loan.dto.response.ApplicationResponse;
import com.lms.loan.entity.Customer;
import com.lms.loan.enum_.LoanPurpose;
import com.lms.loan.exception.CustomerNotFoundException;
import com.lms.loan.exception.InvalidApplicationStateException;
import com.lms.loan.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class LoanFormApplicationServiceImpl implements LoanFormApplicationService {

    private final ApplicationService applicationService;
    private final CustomerRepository customerRepository;

    @Override
    public ApplicationResponse applyHomeLoan(HomeLoanApplicationRequest req, String actorCustomerId, boolean isAdmin) {
        String customerId = resolveCustomerId(req.getCustomerId(), actorCustomerId, isAdmin);

        ApplicationCreateRequest create = buildBase(customerId,
                req.getRequestedAmount(),
                req.getRequestedTenure(),
                LoanPurpose.HOME_LOAN,
                mergeDesc("PropertyType=" + req.getPropertyType() +
                                ", PropertyCity=" + req.getPropertyCity() +
                                ", PropertyValue=" + req.getPropertyValue() +
                                ", DownPayment=" + req.getDownPayment(),
                        req.getPurposeDescription()),
                req.getMonthlyIncome(),
                req.getEmploymentType(),
                req.getEmployerName(),
                req.getCreditScore(),
                req.getAccountHolderName(),
                req.getAccountNumber(),
                req.getIfscCode(),
                req.getBankName(),
                req.getBranchName());
        create.setProductDetails(buildHomeLoanDetails(req));

        return applicationService.createApplication(create, actorCustomerId);
    }

    @Override
    public ApplicationResponse applyPersonalLoan(PersonalLoanApplicationRequest req, String actorCustomerId, boolean isAdmin) {
        String customerId = resolveCustomerId(req.getCustomerId(), actorCustomerId, isAdmin);

        ApplicationCreateRequest create = buildBase(customerId,
                req.getRequestedAmount(),
                req.getRequestedTenure(),
                LoanPurpose.PERSONAL_LOAN,
                mergeDesc("PurposeCategory=" + req.getPurposeCategory() +
                                ", ExistingObligations=" + req.getExistingMonthlyObligations(),
                        req.getPurposeDescription()),
                req.getMonthlyIncome(),
                req.getEmploymentType(),
                req.getEmployerName(),
                req.getCreditScore(),
                req.getAccountHolderName(),
                req.getAccountNumber(),
                req.getIfscCode(),
                req.getBankName(),
                req.getBranchName());
        create.setProductDetails(buildPersonalLoanDetails(req));

        return applicationService.createApplication(create, actorCustomerId);
    }

    @Override
    public ApplicationResponse applyVehicleLoan(VehicleLoanApplicationRequest req, String actorCustomerId, boolean isAdmin) {
        String customerId = resolveCustomerId(req.getCustomerId(), actorCustomerId, isAdmin);

        ApplicationCreateRequest create = buildBase(customerId,
                req.getRequestedAmount(),
                req.getRequestedTenure(),
                LoanPurpose.CAR_LOAN,
                mergeDesc("VehicleType=" + req.getVehicleType() +
                                ", Manufacturer=" + req.getManufacturer() +
                                ", Model=" + req.getModel() +
                                ", ExShowroom=" + req.getExShowroomPrice() +
                                ", OnRoad=" + req.getOnRoadPrice() +
                                ", DownPayment=" + req.getDownPayment() +
                                ", Dealer=" + req.getDealerName(),
                        req.getPurposeDescription()),
                req.getMonthlyIncome(),
                req.getEmploymentType(),
                req.getEmployerName(),
                req.getCreditScore(),
                req.getAccountHolderName(),
                req.getAccountNumber(),
                req.getIfscCode(),
                req.getBankName(),
                req.getBranchName());
        create.setProductDetails(buildVehicleLoanDetails(req));

        return applicationService.createApplication(create, actorCustomerId);
    }

    private String resolveCustomerId(String requestedCustomerId, String actorCustomerId, boolean isAdmin) {
        if (isAdmin && requestedCustomerId != null && !requestedCustomerId.isBlank()) {
            return requestedCustomerId;
        }
        if (actorCustomerId != null && !actorCustomerId.isBlank()) {
            return actorCustomerId;
        }
        if (requestedCustomerId != null && !requestedCustomerId.isBlank()) {
            return requestedCustomerId;
        }
        throw new InvalidApplicationStateException("Unable to resolve customer for application");
    }

    private ApplicationCreateRequest buildBase(String customerId,
                                               BigDecimal amount,
                                               Integer tenure,
                                               LoanPurpose purpose,
                                               String purposeDescription,
                                               BigDecimal monthlyIncome,
                                               String employmentType,
                                               String employerName,
                                               Integer creditScore,
                                               String accountHolderName,
                                               String accountNumber,
                                               String ifscCode,
                                               String bankName,
                                               String branchName) {

        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new CustomerNotFoundException(customerId));

        String phone = customer.getPhone() != null ? customer.getPhone() : customer.getPhoneNumber();
        if (phone == null || phone.isBlank()) {
            throw new InvalidApplicationStateException("Customer phone is missing");
        }

        ApplicationCreateRequest req = new ApplicationCreateRequest();
        req.setCustomerId(customer.getCustomerId());
        req.setCustomerName(customer.getName());
        req.setCustomerEmail(customer.getEmail());
        req.setCustomerPhone(phone);
        req.setRequestedAmount(amount);
        req.setRequestedTenure(tenure);
        req.setPurpose(purpose);
        req.setPurposeDescription(purposeDescription);
        req.setMonthlyIncome(monthlyIncome);
        req.setEmploymentType(employmentType);
        req.setEmployerName(employerName);
        req.setCreditScore(creditScore);
        req.setAccountHolderName(resolveTextField(accountHolderName, "account holder name"));
        req.setAccountNumber(resolveTextField(accountNumber, "account number"));
        req.setIfscCode(resolveTextField(ifscCode, "IFSC code").toUpperCase());
        req.setBankName(resolveTextField(bankName, "bank name"));
        req.setBranchName(resolveTextField(branchName, "branch name"));
        return req;
    }

    private String resolveTextField(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new InvalidApplicationStateException("Missing required field: " + fieldName);
        }
        return value.trim();
    }

    private String mergeDesc(String systemDesc, String userDesc) {
        if (userDesc == null || userDesc.isBlank()) {
            return systemDesc;
        }
        return systemDesc + " | Notes=" + userDesc;
    }

    private Map<String, Object> buildHomeLoanDetails(HomeLoanApplicationRequest request) {
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("product", "HOME_LOAN");
        details.put("propertyType", request.getPropertyType());
        details.put("propertyCity", request.getPropertyCity());
        details.put("propertyValue", request.getPropertyValue());
        details.put("downPayment", request.getDownPayment());
        return details;
    }

    private Map<String, Object> buildPersonalLoanDetails(PersonalLoanApplicationRequest request) {
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("product", "PERSONAL_LOAN");
        details.put("purposeCategory", request.getPurposeCategory());
        details.put("existingObligations", request.getExistingMonthlyObligations());
        return details;
    }

    private Map<String, Object> buildVehicleLoanDetails(VehicleLoanApplicationRequest request) {
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("product", "VEHICLE_LOAN");
        details.put("vehicleType", request.getVehicleType());
        details.put("manufacturer", request.getManufacturer());
        details.put("model", request.getModel());
        details.put("exShowroomPrice", request.getExShowroomPrice());
        details.put("onRoadPrice", request.getOnRoadPrice());
        details.put("downPayment", request.getDownPayment());
        details.put("dealerName", request.getDealerName());
        return details;
    }
}
