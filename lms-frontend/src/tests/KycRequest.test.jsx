import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import KycRequest from "../pages/KycRequest";
import { useAuth } from "../context/AuthContext";
import { getKycByCustomerId, submitKycWithDocuments } from "../services/kycApi";
import { getCustomerDocuments } from "../services/documentApi";

jest.mock("../context/AuthContext", () => ({
  useAuth: jest.fn(),
}));

jest.mock("../services/kycApi", () => ({
  getKycByCustomerId: jest.fn(),
  submitKycWithDocuments: jest.fn(),
}));

jest.mock("../services/documentApi", () => ({
  getCustomerDocuments: jest.fn(),
  uploadDocument: jest.fn(),
  replaceDocument: jest.fn(),
  downloadDocument: jest.fn(),
}));

describe("KycRequest", () => {
  beforeEach(() => {
    jest.clearAllMocks();
    useAuth.mockReturnValue({ user: { customerId: "CUST123", role: "CUSTOMER" } });
    getKycByCustomerId.mockResolvedValue({ data: { data: null } });
    getCustomerDocuments.mockResolvedValue({ data: { data: [] } });
  });

  const renderPage = () =>
    render(
      <MemoryRouter>
        <KycRequest />
      </MemoryRouter>
    );

  test("renders KYC submission form", async () => {
    renderPage();

    expect(await screen.findByText("KYC Submission")).toBeInTheDocument();
    expect(screen.getByLabelText(/Document Type/i)).toBeInTheDocument();
    expect(screen.getByLabelText(/PAN Number/i)).toBeInTheDocument();
    expect(screen.getByRole("button", { name: /Submit KYC/i })).toBeInTheDocument();
  });

  test("validates invalid document number", async () => {
    renderPage();

    await screen.findByText("KYC Submission");
    fireEvent.change(screen.getByLabelText(/PAN Number/i), { target: { value: "INVALID" } });
    fireEvent.click(screen.getByRole("button", { name: /Submit KYC/i }));

    expect(await screen.findByText(/Invalid PAN number format/i)).toBeInTheDocument();
    expect(submitKycWithDocuments).not.toHaveBeenCalled();
  });

  test("submits KYC with required files", async () => {
    submitKycWithDocuments.mockResolvedValue({ data: { success: true } });
    renderPage();

    await screen.findByText("KYC Submission");

    fireEvent.change(screen.getByLabelText(/PAN Number/i), {
      target: { value: "ABCDE1234F" },
    });

    const identityFile = new File(["identity"], "id.pdf", { type: "application/pdf" });
    const photoFile = new File(["photo"], "photo.jpg", { type: "image/jpeg" });
    const incomeFile = new File(["income"], "income.pdf", { type: "application/pdf" });

    fireEvent.change(screen.getByLabelText(/Identity Document File/i), {
      target: { files: [identityFile] },
    });
    fireEvent.change(screen.getByLabelText(/Photo Upload/i), {
      target: { files: [photoFile] },
    });
    fireEvent.change(screen.getByLabelText(/Income Proof Upload/i), {
      target: { files: [incomeFile] },
    });

    fireEvent.click(screen.getByRole("button", { name: /Submit KYC/i }));

    await waitFor(() => {
      expect(submitKycWithDocuments).toHaveBeenCalledTimes(1);
    });
    expect(await screen.findByText(/submitted successfully/i)).toBeInTheDocument();
  });
});
