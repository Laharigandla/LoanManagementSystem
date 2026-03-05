import { useState } from "react";
import { Lock, Eye, EyeOff, Shield, Monitor, MapPin, Clock, CheckCircle, X, AlertTriangle } from "lucide-react";
import { changePassword } from "../services/authApi";
import { extractErrorMessage } from "../utils/apiHelpers";
import "../styles/userSecuritySection.css";
 
const UserSecuritySection = ({ customerId }) => {
  const [showOld, setShowOld] = useState(false);
  const [showNew, setShowNew] = useState(false);
  const [showConfirm, setShowConfirm] = useState(false);
  const [form, setForm] = useState({ oldPassword: "", newPassword: "", confirmPassword: "" });
  const [errors, setErrors] = useState({});
  const [saving, setSaving] = useState(false);
  const [toast, setToast] = useState(null);
 
  const showToast = (msg, type = "success") => {
    setToast({ msg, type });
    setTimeout(() => setToast(null), 3500);
  };
 
  const validate = () => {
    const e = {};
    if (!form.oldPassword) {
      e.oldPassword = "Current password is required";
    }
    if (!form.newPassword || form.newPassword.length < 8) {
      e.newPassword = "Min 8 characters required";
    }
    // Password strength validation
    if (form.newPassword && form.newPassword.length >= 8) {
      const hasUpper = /[A-Z]/.test(form.newPassword);
      const hasLower = /[a-z]/.test(form.newPassword);
      const hasNumber = /[0-9]/.test(form.newPassword);
      const hasSpecial = /[^A-Za-z0-9]/.test(form.newPassword);
      
      if (!hasUpper || !hasLower || !hasNumber || !hasSpecial) {
        e.newPassword = "Password must contain uppercase, lowercase, number, and special character";
      }
    }
    if (form.newPassword !== form.confirmPassword) {
      e.confirmPassword = "Passwords do not match";
    }
    setErrors(e);
    return Object.keys(e).length === 0;
  };
 
  const handleChange = (field, val) => {
    setForm({ ...form, [field]: val });
    if (errors[field]) setErrors({ ...errors, [field]: "" });
  };
 
  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!validate()) return;
    
    setSaving(true);
    try {
      // Call the actual API with correct payload structure
      const payload = {
        currentPassword: form.oldPassword,
        newPassword: form.newPassword
      };
      
      await changePassword(payload);
      
      // Success
      setForm({ oldPassword: "", newPassword: "", confirmPassword: "" });
      showToast("Password changed successfully! You will need to login again.");
      
      // Optional: Redirect to login after a delay
      setTimeout(() => {
        window.location.href = "/login";
      }, 2000);
      
    } catch (err) {
      const errorMsg = extractErrorMessage(err, "Failed to change password");
      showToast(errorMsg, "error");
      setErrors({ oldPassword: errorMsg });
    } finally {
      setSaving(false);
    }
  };
 
  const strengthScore = () => {
    const p = form.newPassword;
    let s = 0;
    if (p.length >= 8) s++;
    if (/[A-Z]/.test(p)) s++;
    if (/[0-9]/.test(p)) s++;
    if (/[^A-Za-z0-9]/.test(p)) s++;
    return s;
  };
 
  const strengthLabel = ["", "Weak", "Fair", "Good", "Strong"];
  const strengthClass = ["", "uss-weak", "uss-fair", "uss-good", "uss-strong"];
  const score = strengthScore();
 
  // Mock security info — replace with real data
  const securityInfo = [
    { icon: <Monitor size={16} />, label: "Last Login Device", value: "Chrome on Windows" },
    { icon: <MapPin size={16} />, label: "Login Location", value: "Chennai, Tamil Nadu" },
    { icon: <Clock size={16} />, label: "Last Login", value: "Today, 10:32 AM" },
    { icon: <Lock size={16} />, label: "Password Last Changed", value: "30 days ago" },
  ];
 
  return (
    <div className="uss-root">
      {toast && (
        <div className={`uss-toast uss-toast-${toast.type}`}>
          {toast.type === "success" ? <CheckCircle size={16} /> : <X size={16} />}
          {toast.msg}
        </div>
      )}
 
      <div className="uss-grid">
        {/* Change Password */}
        <div className="uss-card">
          <div className="uss-card-header">
            <Lock size={16} />
            <h3>Change Password</h3>
          </div>
          <form className="uss-form" onSubmit={handleSubmit}>
            {[
              { field: "oldPassword", label: "Current Password", show: showOld, toggle: () => setShowOld(!showOld) },
              { field: "newPassword", label: "New Password", show: showNew, toggle: () => setShowNew(!showNew) },
              { field: "confirmPassword", label: "Confirm New Password", show: showConfirm, toggle: () => setShowConfirm(!showConfirm) },
            ].map(({ field, label, show, toggle }) => (
              <div key={field} className="uss-field">
                <label>{label}</label>
                <div className="uss-input-wrap">
                  <input
                    type={show ? "text" : "password"}
                    value={form[field]}
                    onChange={(e) => handleChange(field, e.target.value)}
                    placeholder={label}
                    disabled={saving}
                  />
                  <button type="button" className="uss-eye-btn" onClick={toggle} disabled={saving}>
                    {show ? <EyeOff size={16} /> : <Eye size={16} />}
                  </button>
                </div>
                {errors[field] && <p className="uss-error">{errors[field]}</p>}
                {/* Strength bar only for new password */}
                {field === "newPassword" && form.newPassword && (
                  <div className="uss-strength">
                    <div className="uss-strength-bar">
                      {[1, 2, 3, 4].map((i) => (
                        <div key={i} className={`uss-strength-seg ${i <= score ? strengthClass[score] : ""}`}></div>
                      ))}
                    </div>
                    <span className={`uss-strength-label ${strengthClass[score]}`}>{strengthLabel[score]}</span>
                  </div>
                )}
              </div>
            ))}
 
            <div className="uss-password-tips">
              <p>Password must include:</p>
              <ul>
                <li className={form.newPassword.length >= 8 ? "uss-tip-ok" : ""}>At least 8 characters</li>
                <li className={/[A-Z]/.test(form.newPassword) ? "uss-tip-ok" : ""}>One uppercase letter</li>
                <li className={/[0-9]/.test(form.newPassword) ? "uss-tip-ok" : ""}>One number</li>
                <li className={/[^A-Za-z0-9]/.test(form.newPassword) ? "uss-tip-ok" : ""}>One special character</li>
              </ul>
            </div>
 
            <button className="uss-submit-btn" type="submit" disabled={saving}>
              {saving ? "Updating..." : "Update Password"}
            </button>
          </form>
        </div>
 
        {/* Security Info */}
        <div className="uss-card">
          <div className="uss-card-header">
            <Shield size={16} />
            <h3>Login Activity</h3>
          </div>
          <div className="uss-info-list">
            {securityInfo.map((item, i) => (
              <div key={i} className="uss-info-item">
                <span className="uss-info-icon">{item.icon}</span>
                <div>
                  <p className="uss-info-label">{item.label}</p>
                  <p className="uss-info-value">{item.value}</p>
                </div>
              </div>
            ))}
          </div>
 
          {/* Security Alert */}
          <div className="uss-alert">
            <AlertTriangle size={16} />
            <div>
              <p className="uss-alert-title">Stay Secure</p>
              <p className="uss-alert-text">Never share your password or OTP with anyone, including bank staff.</p>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
};
 
export default UserSecuritySection;