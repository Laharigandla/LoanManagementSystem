import { apiClient } from "./http";

const BASE_URL = "/disbursements";

export const createDisbursement = (data) => {
  return apiClient.post(BASE_URL, data);
};

export const getAllDisbursements = () => {
  return apiClient.get(BASE_URL);
};

export const getDisbursementById = (disbursementId) => {
  return apiClient.get(`${BASE_URL}/${disbursementId}`);
};

export const getDisbursementByLoanId = (loanId) => {
  return apiClient.get(`${BASE_URL}/loan/${loanId}`);
};

export const getDisbursementsByCustomerId = (customerId) => {
  return apiClient.get(`${BASE_URL}/customer/${customerId}`);
};

export const getDisbursementsByStatus = (status) => {
  return apiClient.get(`${BASE_URL}/status/${status}`);
};

export const approveDisbursement = (disbursementId, data) => {
  return apiClient.put(`${BASE_URL}/${disbursementId}/approve`, data);
};

export const processDisbursement = (disbursementId) => {
  return apiClient.post(`${BASE_URL}/${disbursementId}/process`);
};

export const retryDisbursement = (disbursementId) => {
  return apiClient.post(`${BASE_URL}/${disbursementId}/retry`);
};

export const cancelDisbursement = (disbursementId, reason) => {
  return apiClient.delete(`${BASE_URL}/${disbursementId}`, {
    params: { reason }
  });
};
