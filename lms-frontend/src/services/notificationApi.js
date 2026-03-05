import { apiClient, unwrapApiData } from "./http";

const BASE = "/notifications";

export const getCustomerNotifications = async (customerId, page = 0, size = 20) => {
  const response = await apiClient.get(`${BASE}/customer/${customerId}`, {
    params: { page, size },
  });
  return unwrapApiData(response);
};

export const getUnreadNotifications = async (customerId) => {
  const response = await apiClient.get(`${BASE}/customer/${customerId}/unread`);
  return unwrapApiData(response);
};

export const getUnreadCount = async (customerId) => {
  const response = await apiClient.get(`${BASE}/customer/${customerId}/unread-count`);
  return unwrapApiData(response);
};

export const markNotificationRead = async (notificationId) => {
  await apiClient.put(`${BASE}/${notificationId}/read`);
};

export const markAllNotificationsRead = async (customerId) => {
  await apiClient.put(`${BASE}/customer/${customerId}/read-all`);
};

export const archiveNotification = async (notificationId) => {
  await apiClient.put(`${BASE}/${notificationId}/archive`);
};

export const deleteNotification = async (notificationId) => {
  await apiClient.delete(`${BASE}/${notificationId}`);
};

export const createNotification = async (payload) => {
  const response = await apiClient.post(BASE, payload);
  return unwrapApiData(response);
};

