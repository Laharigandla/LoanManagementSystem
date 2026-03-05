import React from "react";
import { render, screen, fireEvent, waitFor } from "@testing-library/react";
import "@testing-library/jest-dom";
import CreateCustomer from "../pages/CreateCustomer";
import { createCustomer } from "../services/customerApi";

jest.mock("../services/customerApi");

describe("CreateCustomer Component", () => {
  beforeEach(() => {
    jest.clearAllMocks();
  });

  // ================= POSITIVE TEST CASES =================
  describe("Positive Test Cases", () => {
    test("renders all form fields", () => {
      render(<CreateCustomer />);

      expect(screen.getByText(/register/i)).toBeInTheDocument();
      expect(screen.getByPlaceholderText("Customer Name")).toBeInTheDocument();
      expect(screen.getByPlaceholderText("Email")).toBeInTheDocument();
      expect(screen.getByPlaceholderText("Phone (10 digits)")).toBeInTheDocument();
      expect(screen.getByRole("button", { name: /create/i })).toBeInTheDocument();
    });

    test("accepts valid inputs", () => {
      render(<CreateCustomer />);

      fireEvent.change(screen.getByPlaceholderText("Customer Name"), {
        target: { name: "name", value: "John Doe" },
      });

      fireEvent.change(screen.getByPlaceholderText("Email"), {
        target: { name: "email", value: "john@example.com" },
      });

      fireEvent.change(screen.getByPlaceholderText("Phone (10 digits)"), {
        target: { name: "phone", value: "9876543210" },
      });

      expect(screen.queryByText(/required/i)).not.toBeInTheDocument();
    });

    test("submits form with valid data", async () => {
      createCustomer.mockResolvedValueOnce({ data: { success: true } });
      window.alert = jest.fn();

      render(<CreateCustomer />);

      fireEvent.change(screen.getByPlaceholderText("Customer Name"), {
        target: { name: "name", value: "John Doe" },
      });
      fireEvent.change(screen.getByPlaceholderText("Email"), {
        target: { name: "email", value: "john@example.com" },
      });
      fireEvent.change(screen.getByPlaceholderText("Phone (10 digits)"), {
        target: { name: "phone", value: "9876543210" },
      });

      // ✅ FIX: click submit button instead of form.submit / closest
      fireEvent.click(screen.getByRole("button", { name: /create/i }));

      await waitFor(() =>
        expect(window.alert).toHaveBeenCalledWith(
          "Customer created successfully "
        )
      );

      expect(createCustomer).toHaveBeenCalledWith({
        name: "John Doe",
        email: "john@example.com",
        phone: "9876543210",
      });
    });

    test("clears form after successful submission", async () => {
      createCustomer.mockResolvedValueOnce({ data: { success: true } });
      window.alert = jest.fn();

      render(<CreateCustomer />);

      fireEvent.change(screen.getByPlaceholderText("Customer Name"), {
        target: { name: "name", value: "John Doe" },
      });
      fireEvent.change(screen.getByPlaceholderText("Email"), {
        target: { name: "email", value: "john@example.com" },
      });
      fireEvent.change(screen.getByPlaceholderText("Phone (10 digits)"), {
        target: { name: "phone", value: "9876543210" },
      });

      fireEvent.click(screen.getByRole("button", { name: /create/i }));

      await waitFor(() =>
        expect(screen.getByPlaceholderText("Customer Name")).toHaveValue("")
      );

      expect(screen.getByPlaceholderText("Email")).toHaveValue("");
      expect(screen.getByPlaceholderText("Phone (10 digits)")).toHaveValue("");
    });
  });

  // ================= NEGATIVE TEST CASES =================
  describe("Negative Test Cases", () => {
    test("shows error when name is empty", () => {
      render(<CreateCustomer />);

      fireEvent.click(screen.getByRole("button", { name: /create/i }));

      expect(screen.getByText("Name is required")).toBeInTheDocument();
    });

    test("shows error for short name", () => {
      render(<CreateCustomer />);

      fireEvent.change(screen.getByPlaceholderText("Customer Name"), {
        target: { name: "name", value: "Jo" },
      });

      fireEvent.click(screen.getByRole("button", { name: /create/i }));

      expect(
        screen.getByText("Name must be at least 3 characters")
      ).toBeInTheDocument();
    });

    test("shows error for invalid email", () => {
      render(<CreateCustomer />);

      fireEvent.change(screen.getByPlaceholderText("Email"), {
        target: { name: "email", value: "invalidemail" },
      });

      fireEvent.click(screen.getByRole("button", { name: /create/i }));

      expect(
        screen.getByText(
          "Enter a valid email address (e.g., user@example.com)"
        )
      ).toBeInTheDocument();
    });

    test("shows error for invalid phone number", () => {
      render(<CreateCustomer />);

      fireEvent.change(screen.getByPlaceholderText("Phone (10 digits)"), {
        target: { name: "phone", value: "5123456789" },
      });

      fireEvent.click(screen.getByRole("button", { name: /create/i }));

      expect(
        screen.getByText("Phone number must be 10 digits and start with 6-9")
      ).toBeInTheDocument();
    });

    test("does not call API when validation fails", () => {
      render(<CreateCustomer />);

      fireEvent.click(screen.getByRole("button", { name: /create/i }));

      expect(createCustomer).not.toHaveBeenCalled();
    });

    test("handles API error with message", async () => {
      createCustomer.mockRejectedValueOnce({
        response: { data: { message: "Email already exists" } },
      });

      window.alert = jest.fn();

      render(<CreateCustomer />);

      fireEvent.change(screen.getByPlaceholderText("Customer Name"), {
        target: { name: "name", value: "John Doe" },
      });
      fireEvent.change(screen.getByPlaceholderText("Email"), {
        target: { name: "email", value: "john@example.com" },
      });
      fireEvent.change(screen.getByPlaceholderText("Phone (10 digits)"), {
        target: { name: "phone", value: "9876543210" },
      });

      fireEvent.click(screen.getByRole("button", { name: /create/i }));

      await waitFor(() =>
        expect(window.alert).toHaveBeenCalledWith("Email already exists")
      );
    });

    test("handles API error without message", async () => {
      createCustomer.mockRejectedValueOnce(new Error("Network Error"));
      window.alert = jest.fn();

      render(<CreateCustomer />);

      fireEvent.change(screen.getByPlaceholderText("Customer Name"), {
        target: { name: "name", value: "John Doe" },
      });
      fireEvent.change(screen.getByPlaceholderText("Email"), {
        target: { name: "email", value: "john@example.com" },
      });
      fireEvent.change(screen.getByPlaceholderText("Phone (10 digits)"), {
        target: { name: "phone", value: "9876543210" },
      });

      fireEvent.click(screen.getByRole("button", { name: /create/i }));

      await waitFor(() =>
        expect(window.alert).toHaveBeenCalledWith(
          "Failed to create customer "
        )
      );
    });
  });
});
