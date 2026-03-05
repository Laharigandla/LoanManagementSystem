import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import CreateLoanRequest from "../pages/CreateLoanRequest";
import { useAuth } from "../context/AuthContext";
import {
  getApplicationsByCustomerId,
  submitHomeApplication,
} from "../services/applicationApi";

const mockedNavigate = jest.fn();

jest.mock("../context/AuthContext", () => ({
  useAuth: jest.fn(),
}));

jest.mock("../services/applicationApi", () => ({
  getApplicationsByCustomerId: jest.fn(),
  submitHomeApplication: jest.fn(),
  submitPersonalApplication: jest.fn(),
  submitVehicleApplication: jest.fn(),
}));

jest.mock("react-router-dom", () => ({
  ...jest.requireActual("react-router-dom"),
  useNavigate: () => mockedNavigate,
}));

describe("CreateLoanRequest", () => {
  beforeEach(() => {
    jest.clearAllMocks();
    useAuth.mockReturnValue({ user: { customerId: "CUST123", role: "CUSTOMER" } });
    getApplicationsByCustomerId.mockResolvedValue({ data: { data: [] } });
  });

  const renderPage = () =>
    render(
      <MemoryRouter>
        <CreateLoanRequest />
      </MemoryRouter>
    );

  test("renders home loan form after bootstrap", async () => {
    renderPage();

    expect(await screen.findByText("Home Loan Form")).toBeInTheDocument();
    expect(screen.getByText("Bank Account Details")).toBeInTheDocument();
  });

  test("submits valid home loan payload", async () => {
    submitHomeApplication.mockResolvedValue({ data: { data: { id: "APP1" } } });
    renderPage();

    await screen.findByText("Home Loan Form");

    fireEvent.change(screen.getByLabelText(/Requested Amount/i), { target: { value: "500000" } });
    fireEvent.change(screen.getByLabelText(/Property Value/i), { target: { value: "800000" } });
    fireEvent.change(screen.getByLabelText(/Down Payment/i), { target: { value: "100000" } });
    fireEvent.change(screen.getByLabelText(/Monthly Income/i), { target: { value: "90000" } });
    fireEvent.change(screen.getByLabelText(/Employment Type/i), { target: { value: "FULL_TIME" } });
    fireEvent.change(screen.getByLabelText(/Employer Name/i), { target: { value: "Acme Corp" } });
    fireEvent.change(screen.getByLabelText(/Credit Score/i), { target: { value: "760" } });
    fireEvent.change(screen.getByLabelText(/Property Type/i), { target: { value: "Apartment" } });
    fireEvent.change(screen.getByLabelText(/Property City/i), { target: { value: "Bengaluru" } });

    fireEvent.change(screen.getByLabelText(/Account Holder Name/i), { target: { value: "John Doe" } });
    fireEvent.change(screen.getByLabelText(/Account Number/i), { target: { value: "123456789012" } });
    fireEvent.change(screen.getByLabelText(/IFSC Code/i), { target: { value: "HDFC0123456" } });
    fireEvent.change(screen.getByLabelText(/Bank Name/i), { target: { value: "HDFC" } });
    fireEvent.change(screen.getByLabelText(/Branch Name/i), { target: { value: "MG Road" } });

    fireEvent.click(screen.getByRole("button", { name: /Submit Application/i }));

    await waitFor(() => {
      expect(submitHomeApplication).toHaveBeenCalledWith(
        expect.objectContaining({
          requestedAmount: 500000,
          propertyValue: 800000,
          downPayment: 100000,
          monthlyIncome: 90000,
          creditScore: 760,
          accountHolderName: "John Doe",
          accountNumber: "123456789012",
          ifscCode: "HDFC0123456",
        })
      );
    });

    expect(await screen.findByText(/Loan application submitted successfully/i)).toBeInTheDocument();
  });

  test("shows pending application banner and blocks submit", async () => {
    getApplicationsByCustomerId.mockResolvedValueOnce({
      data: { data: [{ status: "PENDING" }] },
    });

    renderPage();

    expect(await screen.findByText(/pending application under review/i)).toBeInTheDocument();
    expect(screen.getByRole("button", { name: /Submit Application/i })).toBeDisabled();
    expect(submitHomeApplication).not.toHaveBeenCalled();
  });
});
