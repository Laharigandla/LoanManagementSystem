import { apiClient } from "./http";

const BASE_URL = "/payments";

export const createPaymentIntent = (payload) => apiClient.post(`${BASE_URL}/create-intent`, payload);
export const createCheckoutSession = (payload) => apiClient.post(`${BASE_URL}/create-checkout-session`, payload);
export const getCheckoutSessionStatus = (sessionId) => apiClient.get(`${BASE_URL}/checkout-session/${sessionId}`);
export const confirmPayment = (payload) => apiClient.post(`${BASE_URL}/confirm`, payload);
export const getCustomerPayments = (customerId) => apiClient.get(`${BASE_URL}/customer/${customerId}`);
export const getLoanPayments = (loanId) => apiClient.get(`${BASE_URL}/loan/${loanId}`);
export const createRefund = (payload) => apiClient.post(`${BASE_URL}/refund`, payload);
export const getPaymentRefunds = (paymentId) => apiClient.get(`${BASE_URL}/${paymentId}/refunds`);
