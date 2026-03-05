import { useMemo, useState } from "react";
import { CheckCircle, Hash, Mail, Phone, Shield, Upload, User } from "lucide-react";
import { useNavigate } from "react-router-dom";
import { updateCustomer } from "../services/customerApi";
import { extractErrorMessage } from "../utils/apiHelpers";
import "../styles/userProfileSection.css";

const PHONE_REGEX = /^[6-9]\d{9}$/;

const UserProfileSection = ({ customer, kyc, setCustomer }) => {
  const navigate = useNavigate();
  const [editing, setEditing] = useState(false);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");
  const [form, setForm] = useState({
    name: customer?.name || "",
    phone: customer?.phone || "",
    address: customer?.address || "",
  });

  const initials = useMemo(
    () =>
      (customer?.name || "U")
        .split(" ")
        .map((part) => part[0])
        .join("")
        .slice(0, 2)
        .toUpperCase(),
    [customer?.name]
  );

  const normalizedKycStatus = String(kyc?.status || "").toUpperCase();
  const kycLabel = !kyc ? "Not Submitted" : ["APPROVED", "VERIFIED"].includes(normalizedKycStatus) ? "Approved" : kyc.status;

  const validate = () => {
    if (!form.name.trim() || form.name.trim().length < 2) return "Name must be at least 2 characters.";
    if (!PHONE_REGEX.test(form.phone.trim())) return "Phone must be a valid 10-digit mobile number.";
    if (!form.address.trim() || form.address.trim().length < 5) return "Address must be at least 5 characters.";
    return "";
  };

  const onSave = async () => {
    const validationError = validate();
    if (validationError) {
      setError(validationError);
      setSuccess("");
      return;
    }

    setSaving(true);
    setError("");
    setSuccess("");
    try {
      await updateCustomer(customer.customerId, {
        name: form.name.trim(),
        phone: form.phone.trim(),
        address: form.address.trim(),
      });
      setCustomer((prev) => ({
        ...(prev || {}),
        name: form.name.trim(),
        phone: form.phone.trim(),
        address: form.address.trim(),
      }));
      setSuccess("Profile updated successfully.");
      setEditing(false);
    } catch (err) {
      setError(extractErrorMessage(err, "Failed to update profile."));
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="ups-root">
      <div className="ups-hero">
        <div className="ups-hero-avatar"><span>{initials}</span></div>
        <div className="ups-hero-info">
          <h2 className="ups-hero-name">{customer?.name || "-"}</h2>
          <p className="ups-hero-email">{customer?.email || "-"}</p>
          <div className="ups-hero-meta">
            <span className="ups-customer-id">ID: {customer?.customerId || "-"}</span>
          </div>
        </div>
        <button className="ups-edit-btn" onClick={() => setEditing((prev) => !prev)}>
          {editing ? "Cancel" : "Edit Profile"}
        </button>
      </div>

      {error ? <p className="ups-inline-error">{error}</p> : null}
      {success ? <p className="ups-inline-success">{success}</p> : null}

      <div className="ups-grid">
        <div className="ups-card">
          <div className="ups-card-header">
            <User size={16} />
            <h3>Customer Details</h3>
          </div>
          <div className="ups-card-body">
            {editing ? (
              <div className="ups-edit-form">
                <label className="ups-field">
                  Name
                  <input value={form.name} onChange={(e) => setForm((prev) => ({ ...prev, name: e.target.value }))} />
                </label>
                <label className="ups-field">
                  Phone
                  <input
                    value={form.phone}
                    onChange={(e) => setForm((prev) => ({ ...prev, phone: e.target.value.replace(/\D/g, "").slice(0, 10) }))}
                  />
                </label>
                <label className="ups-field">
                  Address
                  <textarea rows={3} value={form.address} onChange={(e) => setForm((prev) => ({ ...prev, address: e.target.value }))} />
                </label>
                <div className="ups-edit-actions">
                  <button className="ups-save-btn" onClick={onSave} disabled={saving}>
                    {saving ? "Saving..." : "Save Changes"}
                  </button>
                </div>
              </div>
            ) : (
              <div className="ups-detail-list">
                <div className="ups-detail-item">
                  <span className="ups-detail-icon"><User size={15} /></span>
                  <div>
                    <p className="ups-detail-label">Full Name</p>
                    <p className="ups-detail-value">{customer?.name || "-"}</p>
                  </div>
                </div>
                <div className="ups-detail-item">
                  <span className="ups-detail-icon"><Mail size={15} /></span>
                  <div>
                    <p className="ups-detail-label">Email</p>
                    <p className="ups-detail-value">{customer?.email || "-"}</p>
                  </div>
                </div>
                <div className="ups-detail-item">
                  <span className="ups-detail-icon"><Phone size={15} /></span>
                  <div>
                    <p className="ups-detail-label">Phone</p>
                    <p className="ups-detail-value">{customer?.phone || "-"}</p>
                  </div>
                </div>
                <div className="ups-detail-item">
                  <span className="ups-detail-icon"><Hash size={15} /></span>
                  <div>
                    <p className="ups-detail-label">Customer ID</p>
                    <p className="ups-detail-value">{customer?.customerId || "-"}</p>
                  </div>
                </div>
                <div className="ups-detail-item">
                  <span className="ups-detail-icon"><Hash size={15} /></span>
                  <div>
                    <p className="ups-detail-label">Address</p>
                    <p className="ups-detail-value">{customer?.address || "-"}</p>
                  </div>
                </div>
              </div>
            )}
          </div>
        </div>

        <div className="ups-card">
          <div className="ups-card-header">
            <Shield size={16} />
            <h3>KYC</h3>
          </div>
          <div className="ups-card-body">
            <p><strong>Status:</strong> {kycLabel}</p>
            <p><strong>Document:</strong> {kyc?.documentType || "-"}</p>
            <p><strong>KYC ID:</strong> {kyc?.kycId || "-"}</p>
            <button className="ups-kyc-btn ups-kyc-primary" onClick={() => navigate("/create-kyc")}>
              <Upload size={14} /> {!kyc ? "Submit KYC" : "View KYC"}
            </button>
          </div>
        </div>

        <div className="ups-card ups-card-full">
          <div className="ups-card-header">
            <CheckCircle size={16} />
            <h3>Profile Notes</h3>
          </div>
          <div className="ups-card-body">
            <div className="ups-account-grid">
              <div className="ups-account-item">
                <p className="ups-account-label">KYC Status</p>
                <p className={`ups-account-value ${["APPROVED", "VERIFIED"].includes(normalizedKycStatus) ? "text-green" : "text-yellow"}`}>{kycLabel}</p>
              </div>
              <div className="ups-account-item">
                <p className="ups-account-label">Customer ID</p>
                <p className="ups-account-value ups-mono">{customer?.customerId || "-"}</p>
              </div>
              <div className="ups-account-item">
                <p className="ups-account-label">Phone</p>
                <p className="ups-account-value">{customer?.phone || "-"}</p>
              </div>
              <div className="ups-account-item">
                <p className="ups-account-label">Address</p>
                <p className="ups-account-value">{customer?.address || "-"}</p>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
};

export default UserProfileSection;
