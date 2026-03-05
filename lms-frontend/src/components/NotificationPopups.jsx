import { useEffect, useRef, useState } from "react";
import { Bell } from "lucide-react";
import { getUnreadNotifications, markNotificationRead } from "../services/notificationApi";
import { extractList } from "../utils/apiHelpers";
import "../styles/notificationPopups.css";

const NotificationPopups = ({ customerId }) => {
  const [queue, setQueue] = useState([]);
  const seenRef = useRef(new Set());
  const timeoutRef = useRef(new Map());
  const normalizeNotification = (item) => {
    if (item?.type === "DOCUMENT_REQUIRED") {
      return {
        ...item,
        title: "Documents Submitted",
        message: "Your documents are submitted. Please wait for admin approval.",
      };
    }
    return item;
  };

  useEffect(() => {
    if (!customerId) return undefined;

    const fetchUnread = async () => {
      try {
        const payload = await getUnreadNotifications(customerId);
        const unread = extractList(payload)
          .map(normalizeNotification)
          .sort((a, b) => new Date(b?.createdAt || 0) - new Date(a?.createdAt || 0));
        const fresh = unread.filter((item) => !seenRef.current.has(item.notificationId));
        fresh.forEach((item) => seenRef.current.add(item.notificationId));
        if (fresh.length > 0) {
          setQueue((prev) => [...fresh, ...prev].slice(0, 3));
        }
      } catch {
        // keep silent for popup polling
      }
    };

    fetchUnread();
    const timer = setInterval(fetchUnread, 3000);
    const timeouts = timeoutRef.current;
    return () => {
      clearInterval(timer);
      timeouts.forEach((tid) => clearTimeout(tid));
      timeouts.clear();
    };
  }, [customerId]);

  useEffect(() => {
    queue.forEach((item) => {
      if (timeoutRef.current.has(item.notificationId)) return;
      const timeoutId = setTimeout(() => {
        dismiss(item.notificationId);
      }, 4000);
      timeoutRef.current.set(item.notificationId, timeoutId);
    });
  }, [queue]);

  const dismiss = async (notificationId) => {
    setQueue((prev) => prev.filter((item) => item.notificationId !== notificationId));
    if (timeoutRef.current.has(notificationId)) {
      clearTimeout(timeoutRef.current.get(notificationId));
      timeoutRef.current.delete(notificationId);
    }
    try {
      await markNotificationRead(notificationId);
    } catch {
      // no-op
    }
  };

  if (queue.length === 0) return null;

  return (
    <div className="notif-popups">
      {queue.map((item) => (
        <div key={item.notificationId} className="notif-popup">
          <div className="notif-popup-head">
            <Bell size={15} />
            <strong>{item.title}</strong>
          </div>
          <p>{item.message}</p>
          <button onClick={() => dismiss(item.notificationId)}>Dismiss</button>
        </div>
      ))}
    </div>
  );
};

export default NotificationPopups;
