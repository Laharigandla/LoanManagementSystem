import { apiClient } from "./http";

const BASE_URL = "/foreclosures";

export const createForeclosure = (payload) =>
  apiClient.post(BASE_URL, payload);

export const getForeclosuresByLoanId = (loanId) =>
  apiClient.get(`${BASE_URL}/loan/${loanId}`);
