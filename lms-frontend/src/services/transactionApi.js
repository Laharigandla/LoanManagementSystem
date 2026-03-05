import { apiClient } from "./http";
import { withIdempotencyHeader } from "../utils/idempotency";

const BASE_URL = "/transactions";

export const processPayment = (data, idempotencyKey) => {
  if (idempotencyKey) {
    return apiClient.post(BASE_URL, data, {
      headers: { "Idempotency-Key": idempotencyKey },
    });
  }
  return apiClient.post(BASE_URL, data);
};

export const getTransactionById = (transactionId) =>
  apiClient.get(`${BASE_URL}/${transactionId}`);

export const getTransactionsByLoanId = (loanId) =>
  apiClient.get(`${BASE_URL}/loan/${loanId}`);

export const getTransactionsByScheduleId = (scheduleId) =>
  apiClient.get(`${BASE_URL}/schedule/${scheduleId}`);

export const getAllTransactions = (page = 0, size = 20, sort = "transactionDate,desc") =>
  apiClient.get(BASE_URL, { params: { page, size, sort } });

export const retryTransaction = (transactionId) =>
  apiClient.post(`${BASE_URL}/${transactionId}/retry`, null, {
    headers: withIdempotencyHeader("txn-retry"),
  });
