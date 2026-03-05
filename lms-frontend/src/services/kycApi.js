import { apiClient } from "./http";

const BASE_URL = "/kyc";

export const createKyc = (data) =>
  apiClient.post(BASE_URL, data);

export const submitKycWithDocuments = (formData) =>
  apiClient.post(`${BASE_URL}/submit`, formData, {
    headers: { "Content-Type": "multipart/form-data" },
  });

export const getAllKycs = () =>
  apiClient.get(BASE_URL);

export const getKycById = (kycId) =>
  apiClient.get(`${BASE_URL}/${kycId}`);

export const getKycByCustomerId = (customerId) =>
  apiClient.get(`${BASE_URL}/customer/${customerId}`);

export const updateKycStatus = (kycId, status) =>
  apiClient.put(`${BASE_URL}/${kycId}/status`, { status });
