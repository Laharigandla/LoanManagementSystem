import { apiClient } from "./http";

const BASE_URL = "/repayment-schedules";

export const getScheduleByLoanId = (loanId) => {
  return apiClient.get(`${BASE_URL}/loan/${loanId}`);
};

export const getScheduleById = (scheduleId) => {
  return apiClient.get(`${BASE_URL}/${scheduleId}`);
};

export const getPendingSchedules = (loanId) => {
  return apiClient.get(`${BASE_URL}/loan/${loanId}/pending`);
};

export const getOverdueSchedules = () => {
  return apiClient.get(`${BASE_URL}/overdue`);
};
