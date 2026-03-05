import { render, screen, waitFor } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import UserDashboard from "../pages/UserDashboard";
import { useAuth } from "../context/AuthContext";
import { getCustomerById } from "../services/customerApi";
import { getKycByCustomerId } from "../services/kycApi";
import { getApplicationsByCustomerId } from "../services/applicationApi";
import { getLoansByCustomerId } from "../services/api";
import { getCheckoutSessionStatus } from "../services/paymentApi";
import { processPayment } from "../services/transactionApi";

jest.mock("../context/AuthContext", () => ({
  useAuth: jest.fn(),
}));

jest.mock("../services/customerApi", () => ({
  getCustomerById: jest.fn(),
}));

jest.mock("../services/kycApi", () => ({
  getKycByCustomerId: jest.fn(),
}));

jest.mock("../services/applicationApi", () => ({
  getApplicationsByCustomerId: jest.fn(),
}));

jest.mock("../services/api", () => ({
  getLoansByCustomerId: jest.fn(),
}));

jest.mock("../services/paymentApi", () => ({
  getCheckoutSessionStatus: jest.fn(),
}));

jest.mock("../services/transactionApi", () => ({
  processPayment: jest.fn(),
}));

describe("User Journey Flow", () => {
  beforeEach(() => {
    jest.clearAllMocks();
    useAuth.mockReturnValue({
      user: { customerId: "CUST1001", name: "Ananya", role: "CUSTOMER" },
      logout: jest.fn(),
    });
    getCustomerById.mockResolvedValue({ data: { data: { customerId: "CUST1001", name: "Ananya" } } });
    getApplicationsByCustomerId.mockResolvedValue({ data: { data: [] } });
    getLoansByCustomerId.mockResolvedValue({ data: { data: [] } });
    getCheckoutSessionStatus.mockResolvedValue({});
    processPayment.mockResolvedValue({});
  });

  test("shows KYC-approved journey and enables loan apply actions", async () => {
    getKycByCustomerId.mockResolvedValue({ data: { data: { status: "APPROVED", kycId: "KYC1" } } });

    render(
      <MemoryRouter>
        <UserDashboard />
      </MemoryRouter>
    );

    expect(await screen.findByText("Welcome back")).toBeInTheDocument();
    expect(screen.getByText("KYC Approved")).toBeInTheDocument();

    const applyButtons = screen.getAllByRole("button", { name: /apply loan/i });
    expect(applyButtons.length).toBeGreaterThan(0);
    applyButtons.forEach((button) => expect(button).toBeEnabled());
    expect(screen.getAllByRole("button", { name: /view kyc status/i }).length).toBeGreaterThan(0);
  });

  test("shows KYC in-review journey and keeps loan apply actions disabled", async () => {
    getKycByCustomerId.mockResolvedValue({ data: { data: { status: "SUBMITTED", kycId: "KYC2" } } });

    render(
      <MemoryRouter>
        <UserDashboard />
      </MemoryRouter>
    );

    expect(await screen.findByText("Welcome back")).toBeInTheDocument();
    expect(screen.getByText("KYC In Review")).toBeInTheDocument();
    expect(screen.getByText("Submitted")).toBeInTheDocument();

    const applyButtons = screen.getAllByRole("button", { name: /apply loan/i });
    expect(applyButtons.length).toBeGreaterThan(0);
    applyButtons.forEach((button) => expect(button).toBeDisabled());
  });

  test("survives missing KYC API response and treats customer as not submitted", async () => {
    getKycByCustomerId.mockRejectedValue(new Error("kyc unavailable"));

    render(
      <MemoryRouter>
        <UserDashboard />
      </MemoryRouter>
    );

    await waitFor(() => {
      expect(screen.getByText("Welcome back")).toBeInTheDocument();
    });
    expect(screen.getByText("KYC Not Submitted")).toBeInTheDocument();
  });
});
