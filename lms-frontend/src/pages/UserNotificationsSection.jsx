import { useCallback, useEffect, useState } from "react";
import { Bell, CheckCircle } from "lucide-react";
import {
  getCustomerNotifications,
  markAllNotificationsRead,
  markNotificationRead,
} from "../services/notificationApi";
import { extractErrorMessage, extractList } from "../utils/apiHelpers";
import "../styles/userNotificationsSection.css";

const UserNotificationsSection = ({ customerId }) => {
  const [notifications, setNotifications] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [markAllLoading, setMarkAllLoading] = useState(false);
  const [markAllProgress, setMarkAllProgress] = useState(0);

  const loadNotifications = useCallback(async () => {
    try {
      setLoading(true);
      setError("");
      const payload = await getCustomerNotifications(customerId, 0, 50);
      const ordered = extractList(payload).sort(
        (a, b) => new Date(b?.createdAt || 0) - new Date(a?.createdAt || 0)
      );
      setNotifications(ordered);
    } catch (err) {
      setError(extractErrorMessage(err, "Unable to load notifications."));
      setNotifications([]);
    } finally {
      setLoading(false);
    }
  }, [customerId]);

  useEffect(() => {
    if (!customerId) return;
    loadNotifications();
  }, [loadNotifications, customerId]);

  const onMarkRead = async (notificationId) => {
    await markNotificationRead(notificationId);
    setNotifications((prev) =>
      prev.map((item) =>
        item.notificationId === notificationId ? { ...item, status: "READ" } : item
      )
    );
  };

  const onMarkAllRead = async () => {
    if (!customerId || markAllLoading) return;
    setMarkAllLoading(true);
    setMarkAllProgress(10);

    const progressTimer = setInterval(() => {
      setMarkAllProgress((prev) => (prev >= 90 ? prev : prev + 10));
    }, 200);

    try {
      await markAllNotificationsRead(customerId);
      setNotifications((prev) => prev.map((item) => ({ ...item, status: "READ" })));
      setMarkAllProgress(100);
    } finally {
      clearInterval(progressTimer);
      setTimeout(() => {
        setMarkAllLoading(false);
        setMarkAllProgress(0);
      }, 250);
    }
  };

  return (
    <div className="uns-root">
      <div className="uns-card">
        <div className="uns-card-header">
          <Bell size={16} />
          <h3>Notifications</h3>
          <button className="uns-save-btn" onClick={onMarkAllRead} disabled={markAllLoading}>
            {markAllLoading ? "Marking..." : "Mark it all"}
          </button>
        </div>
        {markAllLoading ? (
          <div className="uns-progress-wrap" role="status" aria-live="polite">
            <div className="uns-progress-bar" style={{ width: `${markAllProgress}%` }} />
          </div>
        ) : null}
        {loading ? <p>Loading notifications...</p> : null}
        {error ? <p>{error}</p> : null}
        {!loading && !error && notifications.length === 0 ? <p>No notifications yet.</p> : null}
        <div className="uns-notif-list">
          {notifications.map((item) => (
            <div key={item.notificationId} className={`uns-notif-item ${item.status === "READ" ? "" : "uns-notif-info"}`}>
              <span className="uns-notif-icon"><CheckCircle size={16} /></span>
              <div className="uns-notif-body">
                <p className="uns-notif-title">{item.title}</p>
                <p className="uns-notif-message">{item.message}</p>
                <p className="uns-notif-time">
                  {item.createdAt ? new Date(item.createdAt).toLocaleString("en-IN") : "-"}
                </p>
                {item.status !== "READ" ? (
                  <button className="uns-save-btn" onClick={() => onMarkRead(item.notificationId)}>
                    Mark read
                  </button>
                ) : null}
              </div>
            </div>
          ))}
        </div>
      </div>
    </div>
  );
};

export default UserNotificationsSection;
