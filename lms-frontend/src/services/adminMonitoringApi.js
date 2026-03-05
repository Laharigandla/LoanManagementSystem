import { apiClient, unwrapApiData } from "./http";

const BASE = "/admin/repayment-monitoring";

export const getRepaymentOverview = async (params = {}) => {
  const response = await apiClient.get(`${BASE}/overview`, { params });
  return unwrapApiData(response);
};

export const getOverdues = async (params = {}) => {
  const response = await apiClient.get(`${BASE}/overdues`, { params });
  return unwrapApiData(response);
};

export const getFailedTransactions = async (params = {}) => {
  const response = await apiClient.get(`${BASE}/failed-transactions`, { params });
  return unwrapApiData(response);
};

export const getSuspiciousTransactions = async (params = {}) => {
  const response = await apiClient.get(`${BASE}/suspicious-transactions`, { params });
  return unwrapApiData(response);
};

export const retryFailedTransaction = async (transactionId) => {
  const response = await apiClient.post(`${BASE}/retry/${transactionId}`);
  return unwrapApiData(response);
};

export const markManualSettlement = async (scheduleId, payload) => {
  const response = await apiClient.post(`${BASE}/manual-settlement/${scheduleId}`, payload);
  return unwrapApiData(response);
};

export const flagSuspicious = async (transactionId, reason) => {
  const response = await apiClient.post(`${BASE}/flag-suspicious/${transactionId}`, { reason });
  return unwrapApiData(response);
};
