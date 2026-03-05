import { apiClient, clearAuthStorage, setAccessToken, setStoredUser, unwrapApiData } from "./http";

const buildUserFromAuth = (data) => ({
  customerId: data?.customerId || "",
  email: data?.email || "",
  name: data?.name || "",
  role: data?.role || "CUSTOMER",
  is2FAEnabled: Boolean(data?.is2FAEnabled),
});

export const registerUser = async (payload, options = {}) => {
  const { persistSession = true } = options;
  const response = await apiClient.post("/auth/register", payload);
  const data = unwrapApiData(response);
  if (persistSession && data?.accessToken) {
    setAccessToken(data.accessToken);
    setStoredUser(buildUserFromAuth(data));
  } else if (!persistSession) {
    clearAuthStorage();
  }
  return data;
};

export const loginUser = async (payload) => {
  const response = await apiClient.post("/auth/login", payload);
  const data = unwrapApiData(response);
  if (data?.accessToken) {
    setAccessToken(data.accessToken);
    setStoredUser(buildUserFromAuth(data));
  }
  return data;
};

export const refreshSession = async () => {
  const response = await apiClient.post("/auth/refresh", {});
  const data = unwrapApiData(response);
  if (data?.accessToken) {
    setAccessToken(data.accessToken);
    setStoredUser(buildUserFromAuth(data));
  }
  return data;
};

export const logoutUser = async () => {
  try {
    await apiClient.post("/auth/logout", {});
  } catch (error) {
    // Backend may be unavailable; client logout must still succeed locally.
  } finally {
    clearAuthStorage();
  }
};

export const logoutAllDevices = async () => {
  await apiClient.post("/auth/logout-all");
};

export const changePassword = async (payload) => {
  const response = await apiClient.post("/auth/change-password", payload);
  return response.data;
};

export const setup2FA = async () => {
  const response = await apiClient.post("/auth/2fa/setup");
  return unwrapApiData(response);
};

export const verify2FA = async (totpCode) => {
  const response = await apiClient.post("/auth/2fa/verify", { totpCode });
  return response.data;
};

export const disable2FA = async () => {
  const response = await apiClient.post("/auth/2fa/disable");
  return response.data;
};
