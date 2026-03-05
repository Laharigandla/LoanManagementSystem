import { apiClient, unwrapApiData } from "./http";

const BASE = process.env.REACT_APP_AUDIT_BASE_PATH || "/audit";

export const getAuditLogs = async (params = {}) => {
  const response = await apiClient.get(`${BASE}/logs`, { params: { excludeApi: true, ...params } });
  return unwrapApiData(response);
};
