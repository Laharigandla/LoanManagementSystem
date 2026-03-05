import axios from "axios";

const API_BASE_URL =
  process.env.REACT_APP_API_BASE_URL || "http://localhost:8080/api";

const ACCESS_TOKEN_KEY = "accessToken";
const USER_KEY = "authUser";
const memoryStorage = (() => {
  const store = {};
  return {
    getItem: (key) => (Object.prototype.hasOwnProperty.call(store, key) ? store[key] : null),
    setItem: (key, value) => {
      store[key] = value;
    },
    removeItem: (key) => {
      delete store[key];
    },
  };
})();
const sessionStore = typeof window !== "undefined" ? window.sessionStorage : memoryStorage;
const localStore = typeof window !== "undefined" ? window.localStorage : memoryStorage;
const notifyAuthStorageChange = () => {
  if (typeof window !== "undefined") {
    window.dispatchEvent(new Event("auth-storage-change"));
  }
};

export const apiClient = axios.create({
  baseURL: API_BASE_URL,
  withCredentials: true,
});

export const getAccessToken = () =>
  sessionStore.getItem(ACCESS_TOKEN_KEY) || localStore.getItem(ACCESS_TOKEN_KEY);

export const setAccessToken = (token) => {
  if (token) {
    sessionStore.setItem(ACCESS_TOKEN_KEY, token);
    localStore.removeItem(ACCESS_TOKEN_KEY);
  } else {
    sessionStore.removeItem(ACCESS_TOKEN_KEY);
    localStore.removeItem(ACCESS_TOKEN_KEY);
  }
  notifyAuthStorageChange();
};

export const getStoredUser = () => {
  const raw = sessionStore.getItem(USER_KEY) || localStore.getItem(USER_KEY);
  if (!raw) return null;
  try {
    return JSON.parse(raw);
  } catch {
    return null;
  }
};

export const setStoredUser = (user) => {
  if (user) {
    sessionStore.setItem(USER_KEY, JSON.stringify(user));
    localStore.removeItem(USER_KEY);
  } else {
    sessionStore.removeItem(USER_KEY);
    localStore.removeItem(USER_KEY);
  }
  notifyAuthStorageChange();
};

export const clearAuthStorage = () => {
  sessionStore.removeItem(ACCESS_TOKEN_KEY);
  sessionStore.removeItem(USER_KEY);
  localStore.removeItem(ACCESS_TOKEN_KEY);
  localStore.removeItem(USER_KEY);
  notifyAuthStorageChange();
};

apiClient.interceptors.request.use((config) => {
  const token = getAccessToken();
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

apiClient.interceptors.response.use(
  (response) => response,
  async (error) => {
    const originalRequest = error?.config;
    const status = error?.response?.status;

    if (
      status === 401 &&
      originalRequest &&
      !originalRequest._retry &&
      !String(originalRequest.url || "").includes("/auth/login") &&
      !String(originalRequest.url || "").includes("/auth/register") &&
      !String(originalRequest.url || "").includes("/auth/refresh")
    ) {
      originalRequest._retry = true;
      try {
        const refreshResponse = await axios.post(
          `${API_BASE_URL}/auth/refresh`,
          {},
          { withCredentials: true }
        );
        const refreshedToken = refreshResponse?.data?.data?.accessToken;
        if (refreshedToken) {
          setAccessToken(refreshedToken);
          originalRequest.headers = originalRequest.headers || {};
          originalRequest.headers.Authorization = `Bearer ${refreshedToken}`;
          return apiClient(originalRequest);
        }
      } catch {
        clearAuthStorage();
      }
    }

    return Promise.reject(error);
  }
);

export const unwrapApiData = (response) => {
  if (!response) return null;
  const body = response.data;
  if (body && typeof body === "object" && "data" in body) {
    return body.data;
  }
  return body;
};
