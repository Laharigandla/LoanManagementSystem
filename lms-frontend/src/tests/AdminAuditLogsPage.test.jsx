import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { act } from "react";
import AdminAuditLogsPage from "../pages/AdminAuditLogsPage";
import { getAuditLogs } from "../services/auditApi";

jest.mock("../components/AdminLayout", () => ({ children }) => <div>{children}</div>);

jest.mock("../services/auditApi", () => ({
  getAuditLogs: jest.fn(),
}));

const buildResponse = (overrides = {}) => ({
  logs: {
    content: [
      {
        id: "AUD-1",
        timestamp: "2026-02-20T10:00:00.000Z",
        performedBy: "admin1",
        performedByRole: "ADMIN",
        entityType: "LOAN",
        entityId: "LN100",
        action: "LOAN_APPROVED",
        actionDescription: "Approved after review",
        ipAddress: "10.0.0.1",
        requestId: "REQ-1",
        sessionId: "SES-1",
        apiPath: "/loans/approve",
        fieldChanges: JSON.stringify({ status: "APPROVED" }),
        previousState: JSON.stringify({ status: "PENDING" }),
        newState: JSON.stringify({ status: "APPROVED" }),
      },
    ],
    totalElements: 1,
    totalPages: 1,
    pageNumber: 0,
    pageSize: 20,
  },
  countByRole: { ADMIN: 3, MANAGER: 2 },
  countByActor: { admin1: 3 },
  countByApi: { "/loans/approve": 3 },
  countByAction: { LOAN_APPROVED: 3 },
  ...overrides,
});

describe("AdminAuditLogsPage", () => {
  beforeEach(() => {
    jest.clearAllMocks();
    getAuditLogs.mockResolvedValue(buildResponse());
  });

  test("loads logs with default params and renders a row", async () => {
    render(<AdminAuditLogsPage />);

    await waitFor(() => {
      expect(getAuditLogs).toHaveBeenCalledWith(
        expect.objectContaining({
          page: 0,
          size: 20,
          sort: "timestamp,desc",
        })
      );
    });

    expect(await screen.findByText("Audit Logs")).toBeInTheDocument();
    expect((await screen.findAllByText("admin1")).length).toBeGreaterThan(0);
    expect(screen.getAllByText("LOAN_APPROVED").length).toBeGreaterThan(0);
    expect(screen.getByText(/Total:\s*1/i)).toBeInTheDocument();
  });

  test("shows API error when loading fails", async () => {
    getAuditLogs.mockRejectedValueOnce({ response: { data: { message: "Unable to fetch audit data" } } });

    render(<AdminAuditLogsPage />);

    expect(await screen.findByText("Unable to fetch audit data")).toBeInTheDocument();
    expect(screen.getByText(/No audit logs found/i)).toBeInTheDocument();
  });

  test("applies debounced search and filters in API params", async () => {
    jest.useFakeTimers();

    render(<AdminAuditLogsPage />);
    await screen.findByText("Audit Logs");

    fireEvent.change(screen.getByPlaceholderText(/Search actor, action, entity ID/i), {
      target: { value: "admin1" },
    });

    fireEvent.change(screen.getByLabelText(/User role/i), {
      target: { value: "ADMIN" },
    });

    act(() => {
      jest.advanceTimersByTime(400);
    });

    await waitFor(() => {
      const lastCallArgs = getAuditLogs.mock.calls.at(-1)?.[0] || {};
      expect(lastCallArgs.search).toBe("admin1");
      expect(lastCallArgs.performedByRole).toBe("ADMIN");
    });

    jest.useRealTimers();
  });

  test("opens and closes log details modal", async () => {
    render(<AdminAuditLogsPage />);

    const rowCell = (await screen.findAllByText("admin1"))[0];
    fireEvent.click(rowCell.closest("tr"));

    expect(await screen.findByText("Audit Log Details")).toBeInTheDocument();
    expect(screen.getByText(/fieldChanges/i)).toBeInTheDocument();
    expect(screen.getAllByText(/"APPROVED"/i).length).toBeGreaterThan(0);

    fireEvent.click(screen.getByRole("button", { name: /Close/i }));
    await waitFor(() => {
      expect(screen.queryByText("Audit Log Details")).not.toBeInTheDocument();
    });
  });

  test("changes page when Next is clicked", async () => {
    getAuditLogs.mockResolvedValueOnce(
      buildResponse({
        logs: {
          content: [buildResponse().logs.content[0]],
          totalElements: 25,
          totalPages: 3,
          pageNumber: 0,
          pageSize: 20,
        },
      })
    );

    render(<AdminAuditLogsPage />);

    expect(await screen.findByText(/Total:\s*25/i)).toBeInTheDocument();
    fireEvent.click(screen.getByRole("button", { name: /Next/i }));

    await waitFor(() => {
      expect(getAuditLogs).toHaveBeenCalledWith(expect.objectContaining({ page: 1 }));
    });
  });
});
