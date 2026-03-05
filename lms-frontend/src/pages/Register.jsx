import { useMemo, useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { ShieldCheck, AlertCircle } from "lucide-react";
import { useAuth } from "../context/AuthContext";
import { extractErrorMessage } from "../utils/apiHelpers";
import "../styles/authPages.css";
 
const EMAIL_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const PHONE_REGEX = /^\d{10}$/;
 
const Register = () => {
  const { register, loading } = useAuth();
  const navigate = useNavigate();
 
  const [form, setForm] = useState({
    name: "",
    email: "",
    phoneNumber: "",
    address: "",
    password: "",
    confirmPassword: "",
  });
 
  const [touched, setTouched] = useState({});
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");
 
  const passwordRules = useMemo(
    () => ({
      length: form.password.length >= 8,
      upper: /[A-Z]/.test(form.password),
      lower: /[a-z]/.test(form.password),
      number: /\d/.test(form.password),
      symbol: /[@$!%*?&]/.test(form.password),
    }),
    [form.password],
  );
 
  const errors = useMemo(() => {
    const e = {};
    if (form.name.trim().length < 2) e.name = "Enter at least 2 characters";
    if (!EMAIL_REGEX.test(form.email)) e.email = "Enter a valid email";
    if (!PHONE_REGEX.test(form.phoneNumber))
      e.phoneNumber = "Enter 10 digit number";
    if (!Object.values(passwordRules).every(Boolean))
      e.password = "Password rules not satisfied";
    if (form.password !== form.confirmPassword)
      e.confirmPassword = "Passwords do not match";
    if (form.address && form.address.trim().length < 5)
      e.address = "Address too short";
    return e;
  }, [form, passwordRules]);
 
  const hasErrors = Object.keys(errors).length > 0;
 
  const onChange = (field, value) => {
    setError("");
    setSuccess("");
    setForm((p) => ({ ...p, [field]: value }));
  };
 
  const onSubmit = async (e) => {
    e.preventDefault();
    setTouched({
      name: true,
      email: true,
      phoneNumber: true,
      address: true,
      password: true,
      confirmPassword: true,
    });
 
    if (hasErrors) {
      setError("Please correct the highlighted fields");
      return;
    }
 
    try {
      const { confirmPassword, ...payload } = form;
      await register(payload);
      setSuccess("Registration successful. Redirecting to login...");
      setTimeout(() => navigate("/login"), 900);
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };
 
  return (
    <div className="auth-page">
      <section className="auth-layout">
        {/* LEFT */}
        <aside className="auth-left scrollable">
          <div className="auth-left-content">
            <div className="logo">LoanPro</div>
            <h2>Loan Management System</h2>
            <p>
              Secure, compliant, end-to-end platform for customer onboarding,
              KYC, loan processing, disbursement and repayments.
            </p>
            <ul>
              <li>
                <ShieldCheck /> RBI-aligned workflows
              </li>
              <li>
                <ShieldCheck /> Role-based secure access
              </li>
              <li>
                <ShieldCheck /> Full audit visibility
              </li>
            </ul>
          </div>
        </aside>
 
        {/* RIGHT */}
        <main className="auth-right scrollable">
          <form className="auth-form" onSubmit={onSubmit}>
            <h1>Create Account</h1>
            <p className="subtitle">Customer registration</p>
 
            <div className="form-grid">
              {[
                ["Full Name", "name"],
                ["Email", "email"],
                ["Phone Number", "phoneNumber"],
              ].map(([label, key]) => (
                <div key={key} className="form-field">
                  <label>{label} <span className="required">*</span></label>
                  <input
                    value={form[key]}
                    onChange={(e) => onChange(key, e.target.value)}
                    onBlur={() => setTouched((p) => ({ ...p, [key]: true }))}
                  />
                  {touched[key] && errors[key] && (
                    <span className="field-error">{errors[key]}</span>
                  )}
                </div>
              ))}
 
              <div className="form-field full">
                <label>Address</label>
                <input
                  value={form.address}
                  onChange={(e) => onChange("address", e.target.value)}
                  onBlur={() => setTouched((p) => ({ ...p, address: true }))}
                />
                {touched.address && errors.address && (
                  <span className="field-error">{errors.address}</span>
                )}
              </div>
 
              <div className="form-field">
                <label>Password <span className="required">*</span></label>
                <input
                  type="password"
                  value={form.password}
                  onChange={(e) => onChange("password", e.target.value)}
                  onBlur={() => setTouched((p) => ({ ...p, password: true }))}
                />
                {touched.password && errors.password && (
                  <span className="field-error">{errors.password}</span>
                )}
              </div>
 
              <div className="form-field">
                <label>Confirm Password <span className="required">*</span></label>
                <input
                  type="password"
                  value={form.confirmPassword}
                  onChange={(e) => onChange("confirmPassword", e.target.value)}
                  onBlur={() =>
                    setTouched((p) => ({ ...p, confirmPassword: true }))
                  }
                />
                {touched.confirmPassword && errors.confirmPassword && (
                  <span className="field-error">{errors.confirmPassword}</span>
                )}
              </div>
            </div>
 
            {/* PASSWORD RULES */}
            <div className="password-rules">
              <p>Password must contain:</p>
              <ul>
                <li className={passwordRules.length ? "ok" : ""}>
                  At least 8 characters
                </li>
                <li className={passwordRules.upper ? "ok" : ""}>
                  One uppercase letter
                </li>
                <li className={passwordRules.lower ? "ok" : ""}>
                  One lowercase letter
                </li>
                <li className={passwordRules.number ? "ok" : ""}>One number</li>
                <li className={passwordRules.symbol ? "ok" : ""}>
                  One special character
                </li>
              </ul>
            </div>
 
            {error && (
              <div className="form-error">
                <AlertCircle size={16} /> {error}
              </div>
            )}
 
            {success && <div className="form-success">{success}</div>}
 
            <button disabled={loading || hasErrors}>
              {loading ? "Creating account..." : "Register"}
            </button>
 
            <div className="form-footer">
              Already registered? <Link to="/login">Login</Link>
            </div>
          </form>
        </main>
      </section>
    </div>
  );
};
 
export default Register;
