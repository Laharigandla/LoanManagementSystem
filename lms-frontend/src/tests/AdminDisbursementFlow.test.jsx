import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import AdminDisbursementPage from "../pages/AdminDisbursementPage";
import {
  approveDisbursement,
  cancelDisbursement,
  createDisbursement,
  getAllDisbursements,
  processDisbursement,
} from "../services/disbursementApi";
import { getAllLoans } from "../services/api";
import { getAllApplicationsList } from "../services/applicationApi";

jest.mock("../components/AdminLayout", () => ({ children }) => <div>{children}</div>);

jest.mock("../services/disbursementApi", () => ({
  approveDisbursement: jest.fn(),
  cancelDisbursement: jest.fn(),
  createDisbursement: jest.fn(),
  getAllDisbursements: jest.fn(),
  processDisbursement: jest.fn(),
}));

jest.mock("../services/api", () => ({
  getAllLoans: jest.fn(),
}));

jest.mock("../services/applicationApi", () => ({
  getAllApplicationsList: jest.fn(),
}));

jest.mock("../services/notificationApi", () => ({
  createNotification: jest.fn().mockResolvedValue({}),
}));

describe("Admin Disbursement Journey", () => {
  const sanctionedLoan = {
    loanId: "LN100",
    status: "SANCTIONED",
    approvedAmount: 500000,
    customerId: "CUST100",
    customerName: "Ananya",
    accountHolderName: "Ananya",
    accountNumber: "1234567890",
    ifscCode: "SBIN0000123",
    bankName: "SBI",
    branchName: "MG Road",
  };

  const pendingDisbursement = {
    disbursementId: "DB100",
    loanId: "LN100",
    customerId: "CUST100",
    customerName: "Ananya",
    amount: 500000,
    mode: "NEFT",
    status: "PENDING",
    requestedDate: "2026-02-22T10:00:00.000Z",
  };

  beforeEach(() => {
    jest.clearAllMocks();
    getAllLoans.mockResolvedValue({ data: { data: [sanctionedLoan] } });
    getAllApplicationsList.mockResolvedValue({ data: { data: [] } });
    getAllDisbursements.mockResolvedValue({ data: { data: [pendingDisbursement] } });
  });

  test("creates a disbursement request for a sanctioned loan", async () => {
    createDisbursement.mockResolvedValue({ data: { data: { disbursementId: "DB101" } } });

    render(
      <MemoryRouter>
        <AdminDisbursementPage />
      </MemoryRouter>
    );

    expect(await screen.findByText("Disbursement Operations")).toBeInTheDocument();
    expect(await screen.findByRole("option", { name: /LN100/i })).toBeInTheDocument();
    fireEvent.change(screen.getAllByRole("combobox")[0], { target: { value: "LN100" } });
    fireEvent.change(screen.getByRole("spinbutton", { name: /amount/i }), { target: { value: "500000" } });
    fireEvent.submit(screen.getByRole("button", { name: /create disbursement/i }).closest("form"));

    await waitFor(() => {
      expect(createDisbursement).toHaveBeenCalledWith(
        expect.objectContaining({
          loanId: "LN100",
          amount: 500000,
          mode: "NEFT",
        })
      );
    });
  });

  test("approves pending disbursement from queue actions", async () => {
    approveDisbursement.mockResolvedValue({});
    getAllDisbursements.mockResolvedValue({ data: { data: [pendingDisbursement] } });

    render(
      <MemoryRouter>
        <AdminDisbursementPage />
      </MemoryRouter>
    );

    expect((await screen.findAllByText("DB100")).length).toBeGreaterThan(0);
    fireEvent.click(screen.getAllByRole("button", { name: /^approve$/i })[0]);
    fireEvent.click(await screen.findByRole("button", { name: /confirm approve/i }));
    await waitFor(() => expect(approveDisbursement).toHaveBeenCalledWith("DB100", expect.any(Object)));
  });

  test("processes approved disbursement from queue actions", async () => {
    processDisbursement.mockResolvedValue({});
    getAllDisbursements.mockResolvedValue({
      data: {
        data: [{ ...pendingDisbursement, status: "APPROVED", approvedDate: "2026-02-22T11:00:00.000Z" }],
      },
    });

    render(
      <MemoryRouter>
        <AdminDisbursementPage />
      </MemoryRouter>
    );

    await waitFor(() => {
      expect(screen.getAllByRole("button", { name: /^disburse$/i }).length).toBeGreaterThan(0);
    });
    fireEvent.click(screen.getAllByRole("button", { name: /^disburse$/i })[0]);
    fireEvent.click(await screen.findByRole("button", { name: /confirm disburse/i }));
    await waitFor(() => expect(processDisbursement).toHaveBeenCalledWith("DB100"));
  });

  test("shows API error when disbursement creation fails", async () => {
    createDisbursement.mockRejectedValue({ response: { data: { message: "Duplicate disbursement request" } } });

    render(
      <MemoryRouter>
        <AdminDisbursementPage />
      </MemoryRouter>
    );

    expect(await screen.findByText("Disbursement Operations")).toBeInTheDocument();
    expect(await screen.findByRole("option", { name: /LN100/i })).toBeInTheDocument();
    fireEvent.change(screen.getAllByRole("combobox")[0], { target: { value: "LN100" } });
    fireEvent.change(screen.getByRole("spinbutton", { name: /amount/i }), { target: { value: "500000" } });
    fireEvent.submit(screen.getByRole("button", { name: /create disbursement/i }).closest("form"));

    await waitFor(() => {
      expect(createDisbursement).toHaveBeenCalled();
    });
    expect(await screen.findByText(/Duplicate disbursement request|Failed to create disbursement/i)).toBeInTheDocument();
    expect(cancelDisbursement).not.toHaveBeenCalled();
  });
});
