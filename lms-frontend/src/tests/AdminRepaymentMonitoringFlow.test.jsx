import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import AdminRepaymentMonitoringPage from "../pages/AdminRepaymentMonitoringPage";
import {
  getFailedTransactions,
  getOverdues,
  getRepaymentOverview,
  markManualSettlement,
  retryFailedTransaction,
} from "../services/adminMonitoringApi";

jest.mock("../components/AdminLayout", () => ({ children }) => <div>{children}</div>);

jest.mock("../services/adminMonitoringApi", () => ({
  getFailedTransactions: jest.fn(),
  getOverdues: jest.fn(),
  getRepaymentOverview: jest.fn(),
  markManualSettlement: jest.fn(),
  retryFailedTransaction: jest.fn(),
}));

describe("Admin Repayment Monitoring Journey", () => {
  beforeEach(() => {
    jest.clearAllMocks();
    getRepaymentOverview.mockResolvedValue({
      content: [
        {
          loanId: "LN200",
          customerName: "Riya",
          status: "ACTIVE",
          outstandingPrincipal: 120000,
          overdueCount: 1,
          failedTransactionCount: 1,
          updatedAt: "2026-02-22T10:00:00.000Z",
        },
      ],
    });
    getOverdues.mockResolvedValue({
      content: [
        {
          scheduleId: "SCH200",
          loanId: "LN200",
          emiNumber: 5,
          dueDate: "2026-02-20",
          totalDue: 5500,
          updatedAt: "2026-02-22T10:00:00.000Z",
        },
      ],
    });
    getFailedTransactions.mockResolvedValue({
      content: [
        {
          transactionId: "TXN200",
          loanId: "LN200",
          scheduleId: "SCH200",
          status: "FAILED",
          amount: 5500,
          failureReason: "UPI timeout",
          transactionDate: "2026-02-22T09:00:00.000Z",
        },
      ],
    });
  });

  test("executes manual settlement from overdues tab", async () => {
    markManualSettlement.mockResolvedValue({});

    render(
      <MemoryRouter>
        <AdminRepaymentMonitoringPage />
      </MemoryRouter>
    );

    expect(await screen.findByText("Repayment Monitoring")).toBeInTheDocument();
    fireEvent.click(screen.getByRole("button", { name: /overdues/i }));
    fireEvent.click(await screen.findByRole("button", { name: /manual settle/i }));
    fireEvent.click(screen.getByRole("button", { name: /confirm/i }));

    await waitFor(() => {
      expect(markManualSettlement).toHaveBeenCalledWith(
        "SCH200",
        expect.objectContaining({
          amount: 5500,
          mode: "NEFT",
        })
      );
    });
  });

  test("retries failed transaction from failed tab", async () => {
    retryFailedTransaction.mockResolvedValue({});

    render(
      <MemoryRouter>
        <AdminRepaymentMonitoringPage />
      </MemoryRouter>
    );

    expect(await screen.findByText("Repayment Monitoring")).toBeInTheDocument();
    fireEvent.click(screen.getByRole("button", { name: /failed txns/i }));
    fireEvent.click(await screen.findByRole("button", { name: /^retry$/i }));

    await waitFor(() => {
      expect(retryFailedTransaction).toHaveBeenCalledWith("TXN200");
    });
  });

  test("shows load error banner when overview API fails", async () => {
    getRepaymentOverview.mockRejectedValueOnce({ response: { data: { message: "Monitoring API unavailable" } } });

    render(
      <MemoryRouter>
        <AdminRepaymentMonitoringPage />
      </MemoryRouter>
    );

    expect(await screen.findByText("Monitoring API unavailable")).toBeInTheDocument();
  });
});

