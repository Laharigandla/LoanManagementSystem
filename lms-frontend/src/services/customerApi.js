import { apiClient } from "./http";

const BASE_URL = "/customers";

export const createCustomer = (data) => {
  return apiClient.post(BASE_URL, data);
};

export const getAllCustomers = () => {
  return apiClient.get(BASE_URL);
};

export const getCustomerById = (customerId) => {
  return apiClient.get(`${BASE_URL}/${customerId}`);
};

export const updateCustomer = (customerId, data) => {
  return apiClient.put(`${BASE_URL}/${customerId}`, data);
};
