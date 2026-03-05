import { render, screen, waitFor } from "@testing-library/react";
import ViewRequests from "../pages/ViewRequests";
import { getAllLoans } from "../services/api";

jest.mock("../components/AdminLayout", () => ({ children }) => <div>{children}</div>);
jest.mock("../components/AdminListPagination", () => () => <div data-testid="pagination" />);

jest.mock("../services/api", () => ({
  getAllLoans: jest.fn(),
}));

describe("ViewRequests", () => {
  beforeEach(() => {
    jest.resetAllMocks();
  });

  test("shows loading text initially", () => {
    getAllLoans.mockImplementationOnce(
      () =>
        new Promise((resolve) => {
          setTimeout(() => resolve({ data: { data: [] } }), 50);
        })
    );

    render(<ViewRequests />);

    expect(screen.getByText(/Loading loans/i)).toBeInTheDocument();
  });

  test("renders loan data in table", async () => {
    const mockLoans = [
      {
        loanId: 1,
        applicationId: 101,
        customerId: 1001,
        customerName: "John Doe",
        approvedAmount: 500000,
        interestRate: 8.5,
        tenureMonths: 24,
        startDate: "2024-01-01",
        endDate: "2026-01-01",
        status: "APPROVED",
      },
    ];

    getAllLoans.mockResolvedValueOnce({ data: { data: mockLoans } });

    render(<ViewRequests />);

    expect((await screen.findAllByText("John Doe")).length).toBeGreaterThan(0);
    expect(screen.getAllByText("1001").length).toBeGreaterThan(0);
    expect(screen.getAllByText(/5,00,000/).length).toBeGreaterThan(0);
    expect(screen.getAllByText(/8.5/).length).toBeGreaterThan(0);
    expect(screen.getAllByText("APPROVED").length).toBeGreaterThan(0);
  });

  test("shows empty state when API returns no data", async () => {
    getAllLoans.mockResolvedValueOnce({ data: { data: [] } });

    render(<ViewRequests />);

    await waitFor(() => {
      expect(screen.getByText(/No loans found for the selected filter/i)).toBeInTheDocument();
    });
  });

  test("shows error message when API fails", async () => {
    getAllLoans.mockRejectedValueOnce(new Error("API Error"));

    render(<ViewRequests />);

    await waitFor(() => {
      expect(screen.getByText(/Unable to load loans overview/i)).toBeInTheDocument();
    });
  });
});
