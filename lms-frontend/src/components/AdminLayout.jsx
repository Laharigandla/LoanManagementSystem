import { useEffect, useState } from "react";
import { Activity, FileStack, FileText, LayoutDashboard, Shield, TrendingUp, UserCheck } from "lucide-react";
import { Menu } from "lucide-react";
import { Link, useLocation } from "react-router-dom";
import "../styles/adminLayout.css";

const navItems = [
  { to: "/admin/dashboard", label: "Dashboard", icon: <LayoutDashboard size={16} /> },
  { to: "/admin/loan-review", label: "Loan Review", icon: <FileText size={16} /> },
  { to: "/admin/kyc-review", label: "KYC Review", icon: <UserCheck size={16} /> },
  { to: "/admin/disbursements", label: "Disbursements", icon: <FileStack size={16} /> },
  { to: "/admin/repayments", label: "Repayment Monitor", icon: <TrendingUp size={16} /> },
  { to: "/admin/portfolio", label: "Loans Portfolio", icon: <Activity size={16} /> },
  { to: "/admin/audit-logs", label: "Audit Logs", icon: <Shield size={16} /> },
];

const AdminLayout = ({ title, subtitle, children }) => {
  const location = useLocation();
  const isDashboard = location.pathname === "/admin/dashboard";
  const [collapsed, setCollapsed] = useState(() => localStorage.getItem("adminSidebarCollapsed") === "1");
  const [isMobile, setIsMobile] = useState(() => window.innerWidth <= 768);
  const [mobileOpen, setMobileOpen] = useState(false);

  useEffect(() => {
    localStorage.setItem("adminSidebarCollapsed", collapsed ? "1" : "0");
  }, [collapsed]);

  useEffect(() => {
    const media = window.matchMedia("(max-width: 768px)");
    const onChange = (event) => {
      setIsMobile(event.matches);
      if (!event.matches) setMobileOpen(false);
    };
    setIsMobile(media.matches);
    media.addEventListener("change", onChange);
    return () => media.removeEventListener("change", onChange);
  }, []);

  useEffect(() => {
    if (isMobile) setMobileOpen(false);
  }, [location.pathname, isMobile]);

  useEffect(() => {
    if (!isMobile) return;
    document.body.style.overflow = mobileOpen ? "hidden" : "";
    return () => {
      document.body.style.overflow = "";
    };
  }, [mobileOpen, isMobile]);

  const handleToggleSidebar = () => {
    if (isMobile) {
      setMobileOpen((prev) => !prev);
      return;
    }
    setCollapsed((prev) => !prev);
  };

  return (
    <div className={`admx-root ${collapsed ? "collapsed" : ""} ${mobileOpen ? "mobile-open" : ""}`}>
      <aside id="admin-sidebar" className="admx-sidebar">
        <div className="admx-sidebar-head">
          <h2>Admin Dashboard</h2>
          <p>Navigate to operational pages quickly</p>
        </div>
        <nav className="admx-nav">
          {navItems.map((item) => (
            <Link
              key={item.to}
              to={item.to}
              className={`admx-nav-link ${location.pathname === item.to ? "active" : ""}`}
              title={item.label}
              onClick={() => {
                if (isMobile) setMobileOpen(false);
              }}
            >
              {item.icon}
              <span>{item.label}</span>
            </Link>
          ))}
        </nav>
      </aside>
      {isMobile && mobileOpen ? <button type="button" className="admx-mobile-backdrop" onClick={() => setMobileOpen(false)} aria-label="Close sidebar overlay" /> : null}

      <main className="admx-main">
        <header className="admx-topbar">
          <button
            type="button"
            className="admx-toggle-btn"
            onClick={handleToggleSidebar}
            aria-label="Toggle admin sidebar"
            aria-controls="admin-sidebar"
            aria-expanded={isMobile ? mobileOpen : !collapsed}
            title="Toggle sidebar"
          >
            <Menu size={18} />
          </button>
          <div className="admx-topbar-copy">
            <h1>{title}</h1>
            <p>{subtitle}</p>
          </div>
          {!isDashboard ? (
            <Link to="/admin/dashboard" className="admx-back-btn">
              Back to Dashboard
            </Link>
          ) : null}
        </header>
        <div className="admx-content">{children}</div>
      </main>
    </div>
  );
};

export default AdminLayout;

