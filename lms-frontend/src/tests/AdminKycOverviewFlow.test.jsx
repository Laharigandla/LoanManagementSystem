import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import KycOverview from "../pages/KycOverview";
import { useAuth } from "../context/AuthContext";
import { getAllKycs, updateKycStatus } from "../services/kycApi";
import { getCustomerById } from "../services/customerApi";
import { getCustomerDocuments, verifyDocument } from "../services/documentApi";

jest.mock("../context/AuthContext", () => ({
  useAuth: jest.fn(),
}));

jest.mock("../components/AdminLayout", () => ({ children }) => <div>{children}</div>);

jest.mock("../services/kycApi", () => ({
  getAllKycs: jest.fn(),
  updateKycStatus: jest.fn(),
}));

jest.mock("../services/customerApi", () => ({
  getCustomerById: jest.fn(),
}));

jest.mock("../services/documentApi", () => ({
  getCustomerDocuments: jest.fn(),
  verifyDocument: jest.fn(),
  downloadDocument: jest.fn(),
}));

describe("Admin KYC Overview Journey", () => {
  beforeEach(() => {
    jest.clearAllMocks();
    useAuth.mockReturnValue({ user: { customerId: "ADMIN1", role: "ADMIN" } });
    getCustomerById.mockResolvedValue({ data: { data: { name: "Ananya" } } });
    verifyDocument.mockResolvedValue({});
  });

  const kycRecord = {
    kycId: "KYC101",
    customerId: "CUST101",
    customerName: "Ananya",
    status: "SUBMITTED",
    documentType: "PAN",
    createdAt: "2026-02-22T10:00:00.000Z",
  };

  test("loads records and approves KYC after docs are verified", async () => {
    getAllKycs.mockResolvedValue({ data: { data: [kycRecord] } });
    getCustomerDocuments.mockResolvedValue({
      data: {
        data: [
          {
            documentId: "DOC1",
            documentType: "PAN_CARD",
            status: "VERIFIED",
            category: "KYC",
            customerId: "CUST101",
            fileName: "pan.pdf",
          },
        ],
      },
    });
    updateKycStatus.mockResolvedValue({});

    render(
      <MemoryRouter>
        <KycOverview />
      </MemoryRouter>
    );

    expect((await screen.findAllByText("KYC101")).length).toBeGreaterThan(0);
    fireEvent.click(screen.getAllByRole("button", { name: /docs/i })[0]);

    expect(await screen.findByText("Customer Documents")).toBeInTheDocument();
    const approveButton = await screen.findByRole("button", { name: /approve kyc/i });
    await waitFor(() => expect(approveButton).toBeEnabled());
    fireEvent.click(approveButton);

    await waitFor(() => {
      expect(updateKycStatus).toHaveBeenCalledWith("KYC101", "APPROVED");
    });
  });

  test("shows error banner when KYC status update fails", async () => {
    getAllKycs.mockResolvedValue({ data: { data: [kycRecord] } });
    getCustomerDocuments.mockResolvedValue({
      data: { data: [{ documentId: "DOC1", documentType: "PAN_CARD", status: "VERIFIED", category: "KYC" }] },
    });
    updateKycStatus.mockRejectedValue({ response: { data: { message: "KYC update failed" } } });

    render(
      <MemoryRouter>
        <KycOverview />
      </MemoryRouter>
    );

    expect((await screen.findAllByText("KYC101")).length).toBeGreaterThan(0);
    fireEvent.click(screen.getAllByRole("button", { name: /docs/i })[0]);
    const approveButton = await screen.findByRole("button", { name: /approve kyc/i });
    await waitFor(() => expect(approveButton).toBeEnabled());
    fireEvent.click(approveButton);

    await waitFor(() => {
      expect(updateKycStatus).toHaveBeenCalledWith("KYC101", "APPROVED");
    });
    expect(await screen.findByText(/KYC update failed|Failed to update KYC status/i)).toBeInTheDocument();
  });
});
