import { apiClient } from "./http";
import { withIdempotencyHeader } from "../utils/idempotency";

const API_BASE_URL = "/loans";

export const getAllLoans = () =>
  apiClient.get(API_BASE_URL);

export const getLoansByCustomerId = (customerId) =>
  apiClient.get(`${API_BASE_URL}/customer/${customerId}`);

export const getLoanById = (id) =>
  apiClient.get(`${API_BASE_URL}/${id}`);

export const createLoan = (loanData) =>
  apiClient.post(API_BASE_URL, loanData, {
    headers: withIdempotencyHeader("loan"),
  });

export const updateLoanStatus = (id, statusData) =>
  apiClient.put(`${API_BASE_URL}/${id}/status`, statusData);

export const deleteLoan = (id) =>
  apiClient.delete(`${API_BASE_URL}/${id}`);

export const createKyc = (kycData) =>
  apiClient.post(`${API_BASE_URL}/kyc`, kycData);
