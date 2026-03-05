import React from "react";
import { render, screen, fireEvent, waitFor } from "@testing-library/react";
import "@testing-library/jest-dom";
import LoanKyc from "../pages/LoanKyc";
import { createKyc } from "../services/api";

// Mock API
jest.mock("../services/api", () => ({
  createKyc: jest.fn(),
}));

describe("LoanKyc Component", () => {
  beforeEach(() => {
    jest.clearAllMocks();
    window.alert = jest.fn();
  });

  // ================= POSITIVE TEST CASES =================

  test("renders all input fields and submit button", () => {
    render(<LoanKyc />);

    expect(screen.getByPlaceholderText("EMAIL")).toBeInTheDocument();
    expect(screen.getByPlaceholderText("ADDRESS")).toBeInTheDocument();
    expect(screen.getByPlaceholderText("PANNO")).toBeInTheDocument();
    expect(screen.getByPlaceholderText("AADHAARNO")).toBeInTheDocument();
    expect(
      screen.getByRole("button", { name: /submit kyc/i })
    ).toBeInTheDocument();
  });

  test("accepts valid email", () => {
    render(<LoanKyc />);

    fireEvent.change(screen.getByPlaceholderText("EMAIL"), {
      target: { name: "email", value: "test@example.com" },
    });

    expect(screen.queryByText("Invalid email format.")).not.toBeInTheDocument();
  });

  test("accepts valid address", () => {
    render(<LoanKyc />);

    fireEvent.change(screen.getByPlaceholderText("ADDRESS"), {
      target: { name: "address", value: "123 Main Street" },
    });

    expect(
      screen.queryByText("Address must be at least 5 characters.")
    ).not.toBeInTheDocument();
  });

  test("accepts valid PAN number", () => {
    render(<LoanKyc />);

    fireEvent.change(screen.getByPlaceholderText("PANNO"), {
      target: { name: "panNo", value: "ABCDE1234F" },
    });

    expect(
      screen.queryByText("Invalid PAN format (ABCDE1234A).")
    ).not.toBeInTheDocument();
  });

  test("accepts valid Aadhaar number", () => {
    render(<LoanKyc />);

    fireEvent.change(screen.getByPlaceholderText("AADHAARNO"), {
      target: { name: "aadhaarNo", value: "123456789012" },
    });

    expect(
      screen.queryByText("Aadhaar must be 12 digits.")
    ).not.toBeInTheDocument();
  });

  test("submits form successfully with valid data", async () => {
    createKyc.mockImplementationOnce(() => Promise.resolve({ success: true }));

    render(<LoanKyc />);

    fireEvent.change(screen.getByPlaceholderText("EMAIL"), {
      target: { name: "email", value: "valid@email.com" },
    });
    fireEvent.change(screen.getByPlaceholderText("ADDRESS"), {
      target: { name: "address", value: "123 Valid Street" },
    });
    fireEvent.change(screen.getByPlaceholderText("PANNO"), {
      target: { name: "panNo", value: "ABCDE1234F" },
    });
    fireEvent.change(screen.getByPlaceholderText("AADHAARNO"), {
      target: { name: "aadhaarNo", value: "123456789012" },
    });

    fireEvent.click(
      screen.getByRole("button", { name: /submit kyc/i })
    );

    await waitFor(() => {
      expect(createKyc).toHaveBeenCalled();
    });

    expect(createKyc).toHaveBeenCalledWith({
      email: "valid@email.com",
      address: "123 Valid Street",
      panNo: "ABCDE1234F",
      aadhaarNo: "123456789012",
    });
  });

  test("clears form after successful submission", async () => {
    createKyc.mockImplementationOnce(() => Promise.resolve({ success: true }));

    render(<LoanKyc />);

    fireEvent.change(screen.getByPlaceholderText("EMAIL"), {
      target: { name: "email", value: "test@example.com" },
    });
    fireEvent.change(screen.getByPlaceholderText("ADDRESS"), {
      target: { name: "address", value: "Test Address" },
    });
    fireEvent.change(screen.getByPlaceholderText("PANNO"), {
      target: { name: "panNo", value: "ABCDE1234F" },
    });
    fireEvent.change(screen.getByPlaceholderText("AADHAARNO"), {
      target: { name: "aadhaarNo", value: "123456789012" },
    });

    fireEvent.click(
      screen.getByRole("button", { name: /submit kyc/i })
    );

    await waitFor(() => {
      expect(screen.getByPlaceholderText("EMAIL")).toHaveValue("");
    });

    expect(screen.getByPlaceholderText("ADDRESS")).toHaveValue("");
    expect(screen.getByPlaceholderText("PANNO")).toHaveValue("");
    expect(screen.getByPlaceholderText("AADHAARNO")).toHaveValue("");
  });

  test("enables submit button when all fields are valid", () => {
    render(<LoanKyc />);

    fireEvent.change(screen.getByPlaceholderText("EMAIL"), {
      target: { name: "email", value: "valid@email.com" },
    });
    fireEvent.change(screen.getByPlaceholderText("ADDRESS"), {
      target: { name: "address", value: "Valid Address" },
    });
    fireEvent.change(screen.getByPlaceholderText("PANNO"), {
      target: { name: "panNo", value: "ABCDE1234F" },
    });
    fireEvent.change(screen.getByPlaceholderText("AADHAARNO"), {
      target: { name: "aadhaarNo", value: "123456789012" },
    });

    expect(
      screen.getByRole("button", { name: /submit kyc/i })
    ).not.toBeDisabled();
  });

  // ================= NEGATIVE TEST CASES =================

  test("shows error for invalid email", () => {
    render(<LoanKyc />);

    fireEvent.change(screen.getByPlaceholderText("EMAIL"), {
      target: { name: "email", value: "invalidemail" },
    });

    expect(
      screen.getByText("Invalid email format.")
    ).toBeInTheDocument();
  });

  test("shows error for short address", () => {
    render(<LoanKyc />);

    fireEvent.change(screen.getByPlaceholderText("ADDRESS"), {
      target: { name: "address", value: "1234" },
    });

    expect(
      screen.getByText("Address must be at least 5 characters.")
    ).toBeInTheDocument();
  });

  test("shows error for invalid PAN", () => {
    render(<LoanKyc />);

    fireEvent.change(screen.getByPlaceholderText("PANNO"), {
      target: { name: "panNo", value: "abcde1234f" },
    });

    expect(
      screen.getByText("Invalid PAN format (ABCDE1234A).")
    ).toBeInTheDocument();
  });

  test("shows error for invalid Aadhaar", () => {
    render(<LoanKyc />);

    fireEvent.change(screen.getByPlaceholderText("AADHAARNO"), {
      target: { name: "aadhaarNo", value: "12345" },
    });

    expect(
      screen.getByText("Aadhaar must be 12 digits.")
    ).toBeInTheDocument();
  });

  test("prevents submission when fields are empty", () => {
    render(<LoanKyc />);

    fireEvent.click(
      screen.getByRole("button", { name: /submit kyc/i })
    );

    expect(window.alert).toHaveBeenCalledWith(
      "All fields are required."
    );
  });

  test("handles API error on submission", async () => {
    createKyc.mockImplementationOnce(() =>
      Promise.reject(new Error("API Error"))
    );

    render(<LoanKyc />);

    fireEvent.change(screen.getByPlaceholderText("EMAIL"), {
      target: { name: "email", value: "test@example.com" },
    });
    fireEvent.change(screen.getByPlaceholderText("ADDRESS"), {
      target: { name: "address", value: "Test Address" },
    });
    fireEvent.change(screen.getByPlaceholderText("PANNO"), {
      target: { name: "panNo", value: "ABCDE1234F" },
    });
    fireEvent.change(screen.getByPlaceholderText("AADHAARNO"), {
      target: { name: "aadhaarNo", value: "123456789012" },
    });

    fireEvent.click(
      screen.getByRole("button", { name: /submit kyc/i })
    );

    await waitFor(() => {
      expect(window.alert).toHaveBeenCalledWith(
        "Failed to submit KYC"
      );
    });
  });

  test("shows submitting state during API call", async () => {
    createKyc.mockImplementation(
      () => new Promise((resolve) => setTimeout(resolve, 100))
    );

    render(<LoanKyc />);

    fireEvent.change(screen.getByPlaceholderText("EMAIL"), {
      target: { name: "email", value: "test@example.com" },
    });
    fireEvent.change(screen.getByPlaceholderText("ADDRESS"), {
      target: { name: "address", value: "Test Address" },
    });
    fireEvent.change(screen.getByPlaceholderText("PANNO"), {
      target: { name: "panNo", value: "ABCDE1234F" },
    });
    fireEvent.change(screen.getByPlaceholderText("AADHAARNO"), {
      target: { name: "aadhaarNo", value: "123456789012" },
    });

    fireEvent.click(
      screen.getByRole("button", { name: /submit kyc/i })
    );

    expect(
      screen.getByRole("button", { name: /submitting/i })
    ).toBeDisabled();
  });

  test("shows red border for invalid fields", () => {
    render(<LoanKyc />);

    const emailInput = screen.getByPlaceholderText("EMAIL");

    fireEvent.change(emailInput, {
      target: { name: "email", value: "invalid" },
    });

    expect(emailInput).toHaveStyle({ borderColor: "red" });
  });
});
