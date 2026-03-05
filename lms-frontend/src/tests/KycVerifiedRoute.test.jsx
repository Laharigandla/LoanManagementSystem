import { render, screen, waitFor } from "@testing-library/react";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import KycVerifiedRoute from "../components/guards/KycVerifiedRoute";
import { getKycByCustomerId } from "../services/kycApi";
import { useAuth } from "../context/AuthContext";

jest.mock("../services/kycApi", () => ({
  getKycByCustomerId: jest.fn(),
}));

jest.mock("../context/AuthContext", () => ({
  useAuth: jest.fn(),
}));

const renderWithRoutes = () =>
  render(
    <MemoryRouter initialEntries={["/protected"]}>
      <Routes>
        <Route
          path="/protected"
          element={
            <KycVerifiedRoute>
              <div>Protected Content</div>
            </KycVerifiedRoute>
          }
        />
        <Route path="/create-kyc" element={<div>Create KYC Page</div>} />
      </Routes>
    </MemoryRouter>
  );

describe("KycVerifiedRoute", () => {
  beforeEach(() => {
    jest.clearAllMocks();
  });

  test("renders loading state first", () => {
    useAuth.mockReturnValue({ user: { customerId: "CUST1" } });
    getKycByCustomerId.mockImplementation(() => new Promise(() => {}));

    renderWithRoutes();
    expect(screen.getByText("Checking KYC status...")).toBeInTheDocument();
  });

  test("allows access for APPROVED KYC", async () => {
    useAuth.mockReturnValue({ user: { customerId: "CUST2" } });
    getKycByCustomerId.mockResolvedValue({ data: { data: { status: "APPROVED" } } });

    renderWithRoutes();
    expect(await screen.findByText("Protected Content")).toBeInTheDocument();
  });

  test("allows access for legacy VERIFIED KYC", async () => {
    useAuth.mockReturnValue({ user: { customerId: "CUST3" } });
    getKycByCustomerId.mockResolvedValue({ data: { data: { status: "VERIFIED" } } });

    renderWithRoutes();
    expect(await screen.findByText("Protected Content")).toBeInTheDocument();
  });

  test("redirects to create-kyc for REJECTED KYC", async () => {
    useAuth.mockReturnValue({ user: { customerId: "CUST4" } });
    getKycByCustomerId.mockResolvedValue({ data: { data: { status: "REJECTED" } } });

    renderWithRoutes();
    expect(await screen.findByText("Create KYC Page")).toBeInTheDocument();
  });

  test("redirects when API fails", async () => {
    useAuth.mockReturnValue({ user: { customerId: "CUST5" } });
    getKycByCustomerId.mockRejectedValue(new Error("network"));

    renderWithRoutes();
    expect(await screen.findByText("Create KYC Page")).toBeInTheDocument();
  });

  test("redirects without calling API when customerId is absent", async () => {
    useAuth.mockReturnValue({ user: {} });

    renderWithRoutes();

    await waitFor(() => {
      expect(screen.getByText("Create KYC Page")).toBeInTheDocument();
    });
    expect(getKycByCustomerId).not.toHaveBeenCalled();
  });
});

