import { act, render, screen, waitFor, within } from "@testing-library/react";
import NotificationPopups from "../components/NotificationPopups";
import { getUnreadNotifications, markNotificationRead } from "../services/notificationApi";

jest.mock("../services/notificationApi", () => ({
  getUnreadNotifications: jest.fn(),
  markNotificationRead: jest.fn(),
}));

describe("NotificationPopups", () => {
  beforeEach(() => {
    jest.useFakeTimers();
    jest.clearAllMocks();
  });

  afterEach(() => {
    jest.runOnlyPendingTimers();
    jest.useRealTimers();
  });

  test("does not poll when customerId is missing", () => {
    const { container } = render(<NotificationPopups customerId="" />);
    expect(container.firstChild).toBeNull();
    expect(getUnreadNotifications).not.toHaveBeenCalled();
  });

  test("renders unread notifications, normalizes DOCUMENT_REQUIRED, and caps to top 3", async () => {
    getUnreadNotifications.mockResolvedValue([
      {
        notificationId: "n1",
        title: "Old",
        message: "old",
        type: "GENERAL_ANNOUNCEMENT",
        createdAt: "2026-02-20T10:00:00.000Z",
      },
      {
        notificationId: "n2",
        title: "Document Required",
        message: "original message",
        type: "DOCUMENT_REQUIRED",
        createdAt: "2026-02-22T10:00:00.000Z",
      },
      {
        notificationId: "n3",
        title: "Mid",
        message: "mid",
        type: "APPLICATION_SUBMITTED",
        createdAt: "2026-02-21T10:00:00.000Z",
      },
      {
        notificationId: "n4",
        title: "Newest",
        message: "new",
        type: "LOAN_DISBURSED",
        createdAt: "2026-02-22T11:00:00.000Z",
      },
    ]);

    render(<NotificationPopups customerId="CUST-1" />);

    expect(await screen.findByText("Newest")).toBeInTheDocument();
    expect(screen.getByText("Mid")).toBeInTheDocument();
    expect(screen.getByText("Documents Submitted")).toBeInTheDocument();
    expect(screen.queryByText("Old")).not.toBeInTheDocument();
    expect(screen.getByText("Your documents are submitted. Please wait for admin approval.")).toBeInTheDocument();
  });

  test("dismiss button removes notification and marks it as read", async () => {
    getUnreadNotifications.mockResolvedValue([
      {
        notificationId: "n1",
        title: "Loan Sanctioned",
        message: "Approved",
        type: "LOAN_SANCTIONED",
        createdAt: "2026-02-22T11:00:00.000Z",
      },
    ]);
    markNotificationRead.mockResolvedValue();

    render(<NotificationPopups customerId="CUST-2" />);

    const cardTitle = await screen.findByText("Loan Sanctioned");
    const card = cardTitle.closest(".notif-popup");
    expect(card).toBeInTheDocument();
    await act(async () => {
      within(card).getByRole("button", { name: /dismiss/i }).click();
    });

    await waitFor(() => {
      expect(screen.queryByText("Loan Sanctioned")).not.toBeInTheDocument();
    });
    expect(markNotificationRead).toHaveBeenCalledWith("n1");
  });

  test("auto-dismisses after 4 seconds and marks as read", async () => {
    getUnreadNotifications.mockResolvedValue([
      {
        notificationId: "n1",
        title: "Application Submitted",
        message: "Done",
        type: "APPLICATION_SUBMITTED",
        createdAt: "2026-02-22T11:00:00.000Z",
      },
    ]);
    markNotificationRead.mockResolvedValue();

    render(<NotificationPopups customerId="CUST-3" />);

    expect(await screen.findByText("Application Submitted")).toBeInTheDocument();

    await act(async () => {
      jest.advanceTimersByTime(4000);
    });

    await waitFor(() => {
      expect(screen.queryByText("Application Submitted")).not.toBeInTheDocument();
    });
    expect(markNotificationRead).toHaveBeenCalledWith("n1");
  });

  test("handles polling API failure silently", async () => {
    getUnreadNotifications.mockRejectedValue(new Error("network"));
    const { container } = render(<NotificationPopups customerId="CUST-4" />);

    await act(async () => {
      jest.advanceTimersByTime(3000);
    });

    expect(getUnreadNotifications).toHaveBeenCalled();
    expect(container.querySelector(".notif-popups")).toBeNull();
  });
});

