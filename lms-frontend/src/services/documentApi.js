import { apiClient } from "./http";

const BASE_URL = "/documents";

export const uploadDocument = (formData) =>
  apiClient.post(`${BASE_URL}/upload`, formData, {
    headers: { "Content-Type": "multipart/form-data" },
  });

export const getCustomerDocuments = (customerId) =>
  apiClient.get(`${BASE_URL}/customer/${customerId}`);

export const verifyDocument = (documentId, payload) =>
  apiClient.put(`${BASE_URL}/${documentId}/verify`, payload);

export const downloadDocument = (documentId, params) =>
  apiClient.get(`${BASE_URL}/${documentId}/download`, {
    params,
    responseType: "blob",
  });

export const replaceDocument = (documentId, file) => {
  const formData = new FormData();
  formData.append("file", file);
  return apiClient.post(`${BASE_URL}/${documentId}/replace`, formData, {
    headers: { "Content-Type": "multipart/form-data" },
  });
};
