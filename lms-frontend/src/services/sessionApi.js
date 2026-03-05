import { apiClient, unwrapApiData } from "./http";

export const getActiveSessions = async () => {
  const response = await apiClient.get("/sessions");
  return unwrapApiData(response);
};

export const terminateSession = async (sessionId) => {
  const response = await apiClient.delete(`/sessions/${sessionId}`);
  return response.data;
};

