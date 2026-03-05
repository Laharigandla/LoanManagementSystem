import { useState } from "react";
 
import { Link, useLocation, useNavigate } from "react-router-dom";
 
import { ShieldCheck } from "lucide-react";
 
import { useAuth } from "../context/AuthContext";
 
import { extractErrorMessage } from "../utils/apiHelpers";
 
import "../styles/authPages.css";

const EMAIL_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
 
const Login = () => {
  const { login, loading } = useAuth();
 
  const navigate = useNavigate();
 
  const location = useLocation();
 
  const [form, setForm] = useState({
    email: "",
 
    password: "",
  });
 
  const [error, setError] = useState("");
  const [touched, setTouched] = useState({});

  const fieldErrors = {
    email: EMAIL_REGEX.test(form.email) ? "" : "Enter a valid email",
    password: form.password.trim().length >= 8 ? "" : "Enter at least 8 characters",
  };

  const hasClientErrors = Boolean(fieldErrors.email || fieldErrors.password);
 
  const onSubmit = async (e) => {
    e.preventDefault();
    setTouched({ email: true, password: true });
    if (hasClientErrors) {
      setError("Please correct the highlighted fields");
      return;
    }
 
    try {
      const res = await login(form);
 
      navigate(
        location.state?.from ||
          (res?.role === "ADMIN" ? "/admin/dashboard" : "/loans-menu"),
 
        { replace: true },
      );
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };
 
  return (
    <div className="auth-page">
      <section className="auth-layout">
        <aside className="auth-left scrollable">
          <div className="auth-left-content">
            <div className="logo">LoanPro</div>
            <h2>Secure Access</h2>
            <p>Role-based access for customers and administrators.</p>
            <ul>
              <li>
                <ShieldCheck /> Encrypted sessions
              </li>
              <li>
                <ShieldCheck /> MFA supported
              </li>
              <li>
                <ShieldCheck /> Audit ready
              </li>
            </ul>
          </div>
        </aside>
 
        <main className="auth-right">
          <form className="auth-form" onSubmit={onSubmit}>
            <h1>Sign In</h1>
            <p className="subtitle">Access your dashboard</p>
 
            {["email", "password"].map((key) => (
              <div className="form-field" key={key}>
                <label>
                  {key === "email"
                    ? "Email"
                    : "Password"}
                </label>
                <input
                  type={key === "password" ? "password" : "text"}
                  value={form[key]}
                  onBlur={() => setTouched((prev) => ({ ...prev, [key]: true }))}
                  onChange={(e) =>
                    setForm((p) => ({ ...p, [key]: e.target.value }))
                  }
                />
                {touched[key] && fieldErrors[key] ? (
                  <span className="field-error">{fieldErrors[key]}</span>
                ) : null}
              </div>
            ))}
 
            {error && <div className="form-error">{error}</div>}
 
            <button disabled={loading || hasClientErrors}>
              {loading ? "Signing in..." : "Login"}
            </button>
 
            <div className="form-footer">
              New user? <Link to="/register">Create account</Link>
            </div>
          </form>
        </main>
      </section>
    </div>
  );
};
 
export default Login;
 
 
