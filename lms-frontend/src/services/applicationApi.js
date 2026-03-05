import { apiClient } from "./http";

const BASE_URL = "/applications";

export const createApplication = (data, config = {}) => {
  return apiClient.post(BASE_URL, data, config);
};

export const submitHomeApplication = (data, config = {}) => {
  return apiClient.post(`${BASE_URL}/home`, data, config);
};

export const submitPersonalApplication = (data, config = {}) => {
  return apiClient.post(`${BASE_URL}/personal`, data, config);
};

export const submitVehicleApplication = (data, config = {}) => {
  return apiClient.post(`${BASE_URL}/vehicle`, data, config);
};

export const getAllApplications = (page = 0, size = 20) => {
  return apiClient.get(BASE_URL, {
    params: { page, size }
  });
};

export const getAllApplicationsList = () => {
  return apiClient.get(`${BASE_URL}/all`);
};

export const getApplicationStats = () => {
  return apiClient.get(`${BASE_URL}/stats`);
};

export const getApplicationsByCustomerId = (customerId) => {
  return apiClient.get(`${BASE_URL}/customer/${customerId}`);
};

export const getApplicationById = (id) => {
  return apiClient.get(`${BASE_URL}/${id}`);
};

export const reviewApplication = (id, data) => {
  return apiClient.put(`${BASE_URL}/${id}/review`, data);
};
