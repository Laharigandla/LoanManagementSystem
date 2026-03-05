import { Menu, UserRound, Bell, LogOut } from "lucide-react";
import "../styles/navbar.css";
import "../styles/navbarTransactions.css";
import { useEffect, useMemo, useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { createPortal } from "react-dom";
import {
  getCustomerNotifications,
  getUnreadCount,
  markAllNotificationsRead,
  markNotificationRead,
} from "../services/notificationApi";
import { useAuth } from "../context/AuthContext";
import { extractApiData, extractList } from "../utils/apiHelpers";

const Navbar = () => {
  const navigate = useNavigate();
  const { user, isAuthenticated, logout } = useAuth();
  const [dropdown, setDropdown] = useState(false);
  const [notificationDropdown, setNotificationDropdown] = useState(false);
  const [notifications, setNotifications] = useState([]);
  const [unreadCount, setUnreadCount] = useState(0);
  const [bellPulse, setBellPulse] = useState(false);
  const [showLogoutConfirm, setShowLogoutConfirm] = useState(false);

  const isCustomer = user?.role === "CUSTOMER";
  const isAdmin = user?.role === "ADMIN";
  const customerId = user?.customerId;

  const menuItems = useMemo(() => {
    if (!isAuthenticated) {
      return [
        { path: "/login", label: "Login" },
        { path: "/register", label: "Register" },
      ];
    }

    if (isAdmin) {
      return [
        { path: "/admin/dashboard", label: "Admin Dashboard" },
        { path: "/admin/kyc-review", label: "KYC Review" },
        { path: "/admin/loan-review", label: "Loan Review" },
        { path: "/admin/disbursements", label: "Disbursements" },
        { path: "/admin/repayments", label: "Repayment Monitor" },
        { path: "/transactions", label: "Transactions" },
        { path: "/admin/portfolio", label: "Loans Overview" },
      ];
    }

    return [
      { path: "/user-dashboard", label: "Dashboard" },
      { path: "/create-kyc", label: "KYC" },
      { path: "/loans-menu", label: "Apply Loan" },
      { path: "/loans-menu", label: "Loans & EMI" },
      { path: "/transactions", label: "Transactions" },
    ];
  }, [isAdmin, isAuthenticated]);

  useEffect(() => {
    const loadNotifications = async () => {
      if (!isCustomer || !customerId) {
        setNotifications([]);
        setUnreadCount(0);
        return;
      }
      try {
        const [notifPayload, countPayload] = await Promise.allSettled([
          getCustomerNotifications(customerId, 0, 8),
          getUnreadCount(customerId),
        ]);

        if (notifPayload.status === "fulfilled") {
          const ordered = extractList(notifPayload.value).sort(
            (a, b) => new Date(b?.createdAt || 0) - new Date(a?.createdAt || 0)
          );
          setNotifications(ordered);
        } else {
          setNotifications([]);
        }

        if (countPayload.status === "fulfilled") {
          const countValue = Number(extractApiData(countPayload.value) ?? countPayload.value ?? 0);
          const nextCount = Number.isFinite(countValue) ? countValue : 0;
          setUnreadCount((prev) => {
            if (nextCount > prev) {
              setBellPulse(true);
              setTimeout(() => setBellPulse(false), 900);
            }
            return nextCount;
          });
        } else {
          const unread = extractList(notifPayload.value).filter((item) => item.status !== "READ").length;
          setUnreadCount((prev) => {
            if (unread > prev) {
              setBellPulse(true);
              setTimeout(() => setBellPulse(false), 900);
            }
            return unread;
          });
        }
      } catch {
        setNotifications([]);
        setUnreadCount(0);
      }
    };

    loadNotifications();
    const timer = setInterval(loadNotifications, 8000);
    return () => clearInterval(timer);
  }, [customerId, isCustomer]);

  const handleLogout = async () => {
    await logout();
    setDropdown(false);
    setNotificationDropdown(false);
    setShowLogoutConfirm(false);
    navigate("/login");
  };

  const markRead = async (notificationId) => {
    try {
      await markNotificationRead(notificationId);
      setNotifications((prev) =>
        prev.map((item) =>
          item.notificationId === notificationId ? { ...item, status: "READ" } : item
        )
      );
      setUnreadCount((prev) => Math.max(0, prev - 1));
    } catch {
      // no-op
    }
  };

  const markAllRead = async () => {
    if (!customerId) return;
    try {
      await markAllNotificationsRead(customerId);
      setNotifications((prev) => prev.map((item) => ({ ...item, status: "READ" })));
      setUnreadCount(0);
    } catch {
      // no-op
    }
  };

  return (
    <nav className="navbar">
      <h1 className="logo">
        <Link
          to="/"
          onClick={() => {
            setDropdown(false);
            setNotificationDropdown(false);
          }}
        >
          LoanPro
        </Link>
      </h1>

      <ul className="nav-list">
        {isCustomer ? (
          <li
            className="nav-list-item nav-list-item-dropdown"
            onClick={() => {
              setNotificationDropdown(!notificationDropdown);
              setDropdown(false);
            }}
          >
            <div className={`nav-icon-wrapper ${bellPulse ? "bell-pulse" : ""}`}>
              <Bell size={28} />
              {unreadCount > 0 ? (
                <span className="nav-badge">{unreadCount > 99 ? "99+" : unreadCount}</span>
              ) : null}
            </div>
          </li>
        ) : null}

        <li
          className="nav-list-item"
          onClick={() => {
            setDropdown(!dropdown);
            setNotificationDropdown(false);
          }}
        >
          <Menu size={30} />
        </li>

        {isAuthenticated ? (
          <li className="nav-list-item">
            <Link
              to={isAdmin ? "/admin/dashboard" : "/user-dashboard"}
              onClick={() => {
                setDropdown(false);
                setNotificationDropdown(false);
              }}
            >
              <UserRound size={30} />
            </Link>
          </li>
        ) : null}
      </ul>

      {notificationDropdown && isCustomer ? (
        <div className="transactions-dropdown">
          <div className="txn-dropdown-header">
            <Bell size={18} />
            <h3>Notifications</h3>
            {unreadCount > 0 ? (
              <button type="button" className="txn-action-link" onClick={markAllRead}>
                Mark all read
              </button>
            ) : null}
          </div>
          {notifications.length === 0 ? (
            <div className="txn-dropdown-empty">
              <Bell size={40} />
              <p>No notifications yet</p>
            </div>
          ) : (
            <div className="txn-dropdown-list">
              {notifications.map((item) => (
                <div
                  key={item.notificationId}
                  className={`txn-dropdown-item ${item.status !== "READ" ? "notif-unread" : ""}`}
                >
                  <div className="txn-dropdown-left">
                    <div className="txn-status-dot" />
                    <div className="txn-info">
                      <p className="txn-title">{item.title || "Notification"}</p>
                      <p className="txn-message">{item.message || "-"}</p>
                      <p className="txn-date">
                        {item.createdAt
                          ? new Date(item.createdAt).toLocaleDateString("en-IN", {
                              day: "numeric",
                              month: "short",
                            })
                          : "-"}
                      </p>
                    </div>
                  </div>
                  {item.status !== "READ" ? (
                    <button
                      type="button"
                      className="txn-action-link"
                      onClick={() => markRead(item.notificationId)}
                    >
                      Mark read
                    </button>
                  ) : (
                    <span className="txn-status-badge">Read</span>
                  )}
                </div>
              ))}
            </div>
          )}
        </div>
      ) : null}

      {dropdown ? (
        <div className="dropdown">
          <ul className="dropdown-list">
            {menuItems.map((item, index) => (
              <li key={`${item.path}-${item.label}-${index}`} className="dropdown-list-item" onClick={() => setDropdown(false)}>
                <Link to={item.path}>{item.label}</Link>
              </li>
            ))}
            {isAuthenticated ? (
              <li
                className="dropdown-list-item"
                onClick={() => {
                  setDropdown(false);
                  setShowLogoutConfirm(true);
                }}
              >
                  <LogOut size={16} /> Logout
              </li>
            ) : null}
          </ul>
        </div>
      ) : null}

      {showLogoutConfirm ? createPortal(
        <div className="nav-confirm-backdrop" onClick={() => setShowLogoutConfirm(false)}>
          <div className="nav-confirm-modal" onClick={(event) => event.stopPropagation()}>
            <h3>Confirm Logout</h3>
            <p>Are you sure you want to exit?</p>
            <div className="nav-confirm-actions">
              <button type="button" onClick={() => setShowLogoutConfirm(false)}>
                Cancel
              </button>
              <button type="button" className="danger" onClick={handleLogout}>
                Yes, Logout
              </button>
            </div>
          </div>
        </div>
      , document.body) : null}
    </nav>
  );
};

export default Navbar;
