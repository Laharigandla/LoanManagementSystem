package com.lms.loan.service;

import java.util.List;

import com.lms.loan.dto.request.KycCreateRequest;
import com.lms.loan.dto.response.KycResponse;
import com.lms.loan.dto.request.KycStatusUpdateRequest;
//resolved1
public interface KycService {

    KycResponse createKyc(KycCreateRequest request);

    KycResponse getKycById(String kycId, String actor, boolean adminUser);

    KycResponse getKycByCustomerId(String customerId);

    List<KycResponse> getAllKycs();

    KycResponse updateKycStatus(String kycId, KycStatusUpdateRequest request);
}
