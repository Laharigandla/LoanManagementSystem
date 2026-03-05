import {
  createLoan,
  deleteLoan,
  getAllLoans,
  getLoanById,
  updateLoanStatus,
} from "../services/api";
import { apiClient } from "../services/http";

jest.mock("../services/http", () => ({
  apiClient: {
    get: jest.fn(),
    post: jest.fn(),
    put: jest.fn(),
    delete: jest.fn(),
  },
}));

describe("Loan API Service", () => {
  afterEach(() => {
    jest.clearAllMocks();
  });

  test("getAllLoans calls apiClient.get with loans base path", async () => {
    const mockResponse = { data: [] };
    apiClient.get.mockResolvedValueOnce(mockResponse);

    const result = await getAllLoans();

    expect(apiClient.get).toHaveBeenCalledWith("/loans");
    expect(result).toEqual(mockResponse);
  });

  test("getLoanById calls apiClient.get with loan id", async () => {
    const mockResponse = { data: { loanId: 1 } };
    apiClient.get.mockResolvedValueOnce(mockResponse);

    const result = await getLoanById(1);

    expect(apiClient.get).toHaveBeenCalledWith("/loans/1");
    expect(result).toEqual(mockResponse);
  });

  test("createLoan calls apiClient.post with loan data and idempotency header", async () => {
    const loanData = { amount: 500000 };
    const mockResponse = { data: { status: "CREATED" } };
    apiClient.post.mockResolvedValueOnce(mockResponse);

    const result = await createLoan(loanData);

    expect(apiClient.post).toHaveBeenCalledWith(
      "/loans",
      loanData,
      expect.objectContaining({
        headers: expect.objectContaining({
          "Idempotency-Key": expect.any(String),
        }),
      })
    );
    expect(result).toEqual(mockResponse);
  });

  test("updateLoanStatus calls apiClient.put with id and status data", async () => {
    const statusData = { status: "APPROVED" };
    const mockResponse = { data: { success: true } };
    apiClient.put.mockResolvedValueOnce(mockResponse);

    const result = await updateLoanStatus(10, statusData);

    expect(apiClient.put).toHaveBeenCalledWith("/loans/10/status", statusData);
    expect(result).toEqual(mockResponse);
  });

  test("deleteLoan calls apiClient.delete with id", async () => {
    const mockResponse = { data: { deleted: true } };
    apiClient.delete.mockResolvedValueOnce(mockResponse);

    const result = await deleteLoan(5);

    expect(apiClient.delete).toHaveBeenCalledWith("/loans/5");
    expect(result).toEqual(mockResponse);
  });
});
