import React from "react";
import { render, screen, fireEvent, waitFor } from "@testing-library/react";
import "@testing-library/jest-dom";
import { BrowserRouter } from "react-router-dom";
import LoanApplicationForm from "../pages/LoanApplicationForm";
import { createLoan } from "../services/api";

// Mock API
jest.mock("../services/api", () => ({
  createLoan: jest.fn(),
}));

// Mock Link (avoid router context issues)
jest.mock("react-router-dom", () => ({
  ...jest.requireActual("react-router-dom"),
  Link: ({ children, to }) => <a href={to}>{children}</a>,
}));

const renderWithRouter = (ui) =>
  render(<BrowserRouter>{ui}</BrowserRouter>);

describe("LoanApplicationForm Component", () => {
  beforeEach(() => {
    jest.clearAllMocks();
    jest.spyOn(Date, "now").mockReturnValue(1640000000000);
    window.alert = jest.fn();
  });

  afterEach(() => {
    jest.restoreAllMocks();
  });

  // ================= POSITIVE TEST CASES =================

  test("renders all form fields", () => {
    renderWithRouter(<LoanApplicationForm />);

    expect(screen.getByText("Loan Application Form")).toBeInTheDocument();
    expect(screen.getByLabelText(/Full Name/i)).toBeInTheDocument();
    expect(screen.getByLabelText(/Email/i)).toBeInTheDocument();
    expect(screen.getByLabelText(/Loan Product/i)).toBeInTheDocument();
    expect(screen.getByLabelText(/Loan Amount/i)).toBeInTheDocument();
    expect(screen.getByRole("slider")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: /submit/i })).toBeInTheDocument();
  });

  test("updates input fields on change", () => {
    renderWithRouter(<LoanApplicationForm />);

    fireEvent.change(screen.getByLabelText(/Full Name/i), {
      target: { value: "John Doe" },
    });

    expect(screen.getByLabelText(/Full Name/i)).toHaveValue("John Doe");
  });

  test("updates loan tenure slider", () => {
    renderWithRouter(<LoanApplicationForm />);

    fireEvent.change(screen.getByRole("slider"), {
      target: { value: "120" },
    });

    expect(screen.getByText("120")).toBeInTheDocument();
  });

  test("submits form successfully with valid data", async () => {
    createLoan.mockImplementationOnce(() => Promise.resolve({}));

    renderWithRouter(<LoanApplicationForm />);

    fireEvent.change(screen.getByLabelText(/Full Name/i), {
      target: { value: "John Doe" },
    });
    fireEvent.change(screen.getByLabelText(/Email/i), {
      target: { value: "john@example.com" },
    });
    fireEvent.change(screen.getByLabelText(/Loan Product/i), {
      target: { value: "Home Loan" },
    });
    fireEvent.change(screen.getByLabelText(/Loan Amount/i), {
      target: { value: "500000" },
    });
    fireEvent.change(screen.getByRole("slider"), {
      target: { value: "120" },
    });

    fireEvent.click(screen.getByRole("button", { name: /submit/i }));

    // wait ONLY for async call
    await waitFor(() => {
      expect(createLoan).toHaveBeenCalled();
    });

    // then assert everything else
    expect(window.alert).toHaveBeenCalledWith(
      "Loan application submitted successfully"
    );

    const payload = createLoan.mock.calls[0][0];
    expect(payload).toMatchObject({
      applicationId: 1640000000000,
      customerId: 1,
      approvedAmount: 500000,
      interestRate: 10.5,
      tenureMonths: 120,
      status: "ACTIVE",
    });
  });

  test("renders back to home link", () => {
    renderWithRouter(<LoanApplicationForm />);

    const link = screen.getByText("Back to home");
    expect(link).toBeInTheDocument();
    expect(link).toHaveAttribute("href", "/");
  });

  // ================= NEGATIVE TEST CASES =================

  test("required fields are marked as required", () => {
    renderWithRouter(<LoanApplicationForm />);

    expect(screen.getByLabelText(/Full Name/i)).toHaveAttribute("required");
    expect(screen.getByLabelText(/Email/i)).toHaveAttribute("required");
    expect(screen.getByLabelText(/Loan Product/i)).toHaveAttribute("required");
    expect(screen.getByLabelText(/Loan Amount/i)).toHaveAttribute("required");
    expect(screen.getByRole("slider")).toHaveAttribute("required");
  });

  test("shows error alert when API fails", async () => {
    createLoan.mockImplementationOnce(() =>
      Promise.reject(new Error("API Error"))
    );

    renderWithRouter(<LoanApplicationForm />);

    fireEvent.change(screen.getByLabelText(/Full Name/i), {
      target: { value: "John Doe" },
    });
    fireEvent.change(screen.getByLabelText(/Email/i), {
      target: { value: "john@example.com" },
    });
    fireEvent.change(screen.getByLabelText(/Loan Product/i), {
      target: { value: "Home Loan" },
    });
    fireEvent.change(screen.getByLabelText(/Loan Amount/i), {
      target: { value: "500000" },
    });
    fireEvent.change(screen.getByRole("slider"), {
      target: { value: "60" },
    });

    fireEvent.click(screen.getByRole("button", { name: /submit/i }));

    await waitFor(() => {
      expect(window.alert).toHaveBeenCalledWith(
        "Failed to submit loan application"
      );
    });
  });

  test("logs error to console when API fails", async () => {
    const consoleSpy = jest
      .spyOn(console, "error")
      .mockImplementation(() => {});
    createLoan.mockImplementationOnce(() =>
      Promise.reject(new Error("API Error"))
    );

    renderWithRouter(<LoanApplicationForm />);

    fireEvent.change(screen.getByLabelText(/Full Name/i), {
      target: { value: "John Doe" },
    });
    fireEvent.change(screen.getByLabelText(/Email/i), {
      target: { value: "john@example.com" },
    });
    fireEvent.change(screen.getByLabelText(/Loan Product/i), {
      target: { value: "Home Loan" },
    });
    fireEvent.change(screen.getByLabelText(/Loan Amount/i), {
      target: { value: "500000" },
    });
    fireEvent.change(screen.getByRole("slider"), {
      target: { value: "60" },
    });

    fireEvent.click(screen.getByRole("button", { name: /submit/i }));

    await waitFor(() => {
      expect(consoleSpy).toHaveBeenCalled();
    });

    consoleSpy.mockRestore();
  });

  test("converts loan amount and tenure to numbers", async () => {
    createLoan.mockImplementationOnce(() => Promise.resolve({}));

    renderWithRouter(<LoanApplicationForm />);

    fireEvent.change(screen.getByLabelText(/Full Name/i), {
      target: { value: "John Doe" },
    });
    fireEvent.change(screen.getByLabelText(/Email/i), {
      target: { value: "john@example.com" },
    });
    fireEvent.change(screen.getByLabelText(/Loan Product/i), {
      target: { value: "Home Loan" },
    });
    fireEvent.change(screen.getByLabelText(/Loan Amount/i), {
      target: { value: "500000" },
    });
    fireEvent.change(screen.getByRole("slider"), {
      target: { value: "120" },
    });

    fireEvent.click(screen.getByRole("button", { name: /submit/i }));

    await waitFor(() => {
      expect(createLoan).toHaveBeenCalled();
    });

    const payload = createLoan.mock.calls[0][0];
    expect(typeof payload.approvedAmount).toBe("number");
    expect(typeof payload.tenureMonths).toBe("number");
  });
});
