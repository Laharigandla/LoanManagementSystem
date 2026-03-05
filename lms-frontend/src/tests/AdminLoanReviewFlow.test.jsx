import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import ApplicationReviewPage from "../pages/ApplicationReviewPage";
import { getAllApplicationsList, reviewApplication } from "../services/applicationApi";

jest.mock("../components/AdminLayout", () => ({ children }) => <div>{children}</div>);

jest.mock("../services/applicationApi", () => ({
  getAllApplicationsList: jest.fn(),
  reviewApplication: jest.fn(),
}));

jest.mock("../services/notificationApi", () => ({
  createNotification: jest.fn().mockResolvedValue({}),
}));

describe("Admin Loan Review Journey", () => {
  const pendingApp = {
    id: "APP500",
    customerId: "CUST500",
    customerName: "Riya Sharma",
    customerEmail: "riya@example.com",
    requestedAmount: 250000,
    requestedTenure: 24,
    purpose: "PERSONAL_LOAN",
    status: "PENDING",
    appliedDate: "2026-02-22T10:00:00.000Z",
  };

  beforeEach(() => {
    jest.clearAllMocks();
    getAllApplicationsList.mockResolvedValue({ data: { data: [pendingApp] } });
  });

  test("sanctions a pending loan application", async () => {
    reviewApplication.mockResolvedValue({});

    render(
      <MemoryRouter>
        <ApplicationReviewPage />
      </MemoryRouter>
    );

    expect((await screen.findAllByText("APP500")).length).toBeGreaterThan(0);
    fireEvent.click(screen.getAllByRole("button", { name: /sanction/i })[0]);
    expect(await screen.findByText(/define sanction terms/i)).toBeInTheDocument();

    fireEvent.click(screen.getByRole("button", { name: /confirm sanction/i }));

    await waitFor(() => {
      expect(reviewApplication).toHaveBeenCalledWith(
        "APP500",
        expect.objectContaining({
          status: "APPROVED",
          approvedAmount: expect.any(Number),
          approvedTenure: expect.any(Number),
          approvedInterestRate: expect.any(Number),
        })
      );
    });
  });

  test("rejects application with mandatory reason", async () => {
    reviewApplication.mockResolvedValue({});

    render(
      <MemoryRouter>
        <ApplicationReviewPage />
      </MemoryRouter>
    );

    expect((await screen.findAllByText("APP500")).length).toBeGreaterThan(0);
    fireEvent.click(screen.getAllByRole("button", { name: /^reject$/i })[0]);
    expect(await screen.findByText(/add rejection reason/i)).toBeInTheDocument();

    const rejectButton = screen.getByRole("button", { name: /confirm reject/i });
    expect(rejectButton).toBeDisabled();

    fireEvent.change(screen.getByPlaceholderText(/reason for rejection/i), {
      target: { value: "Income documents inconsistent" },
    });
    expect(rejectButton).toBeEnabled();
    fireEvent.click(rejectButton);

    await waitFor(() => {
      expect(reviewApplication).toHaveBeenCalledWith(
        "APP500",
        expect.objectContaining({
          status: "REJECTED",
          rejectionReason: "Income documents inconsistent",
        })
      );
    });
  });

  test("shows API failure message for sanction action", async () => {
    reviewApplication.mockRejectedValue({ response: { data: { message: "Approval blocked by policy" } } });

    render(
      <MemoryRouter>
        <ApplicationReviewPage />
      </MemoryRouter>
    );

    expect((await screen.findAllByText("APP500")).length).toBeGreaterThan(0);
    fireEvent.click(screen.getAllByRole("button", { name: /sanction/i })[0]);
    fireEvent.click(await screen.findByRole("button", { name: /confirm sanction/i }));

    expect(await screen.findByText("Approval blocked by policy")).toBeInTheDocument();
  });
});
