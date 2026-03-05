import { useEffect, useMemo, useState } from "react";
import { useNavigate } from "react-router-dom";
import { AlertCircle, Download, Eye, FileCheck2, ShieldCheck, Upload } from "lucide-react";
import { useAuth } from "../context/AuthContext";
import { getKycByCustomerId, submitKycWithDocuments } from "../services/kycApi";
import { downloadDocument, getCustomerDocuments, replaceDocument, uploadDocument } from "../services/documentApi";
import { extractApiData, extractErrorMessage } from "../utils/apiHelpers";
import "../styles/kycRequest.css";

const DOC_NUMBER_REGEX = {
  PAN: /^[A-Z]{5}[0-9]{4}[A-Z]$/,
  AADHAR: /^\d{12}$/,
  PASSPORT: /^[A-Z][0-9]{7}$/,
  DRIVING_LICENSE: /^.{10,30}$/,
};

const KYC_TO_DOCUMENT_TYPE = {
  PAN: "PAN_CARD",
  AADHAR: "AADHAR_CARD",
  PASSPORT: "PASSPORT",
  DRIVING_LICENSE: "DRIVING_LICENSE",
};

const DOC_TYPE_LABELS = {
  AADHAR_CARD: "Aadhaar Card",
  PAN_CARD: "PAN Card",
  PASSPORT: "Passport",
  DRIVING_LICENSE: "Driving License",
  PHOTOGRAPH: "Photograph",
  SALARY_SLIP: "Income Proof",
};

const ALLOWED_FILE_TYPES = ["application/pdf", "image/jpeg", "image/png"];
const MAX_FILE_SIZE_BYTES = 5 * 1024 * 1024;
const isKycApproved = (status) => ["VERIFIED", "APPROVED"].includes(String(status || "").toUpperCase());

const KycRequest = () => {
  const { user } = useAuth();
  const navigate = useNavigate();
  const [kyc, setKyc] = useState(null);
  const [documents, setDocuments] = useState([]);
  const [loading, setLoading] = useState(false);
  const [downloadingId, setDownloadingId] = useState("");
  const [checking, setChecking] = useState(true);
  const [errors, setErrors] = useState({});
  const [message, setMessage] = useState("");
  const [docPreview, setDocPreview] = useState({ open: false, fileName: "", mimeType: "", objectUrl: "" });
  const [file, setFile] = useState(null);
  const [photoFile, setPhotoFile] = useState(null);
  const [incomeProofFile, setIncomeProofFile] = useState(null);
  const [reuploadFiles, setReuploadFiles] = useState({});
  const [reuploadingType, setReuploadingType] = useState("");
  const [form, setForm] = useState({
    documentType: "PAN",
    documentNumber: "",
  });

  const kycDocuments = useMemo(
    () => {
      const strictMatches = documents.filter((item) => {
        const category = String(item.category || "").toUpperCase();
        const entityType = String(item.entityType || "").toUpperCase();
        const entityId = String(item.entityId || item.kycId || "");
        const currentKycId = String(kyc?.kycId || "");
        return (
          category === "KYC" ||
          entityType === "KYC" ||
          (currentKycId && entityId && entityId === currentKycId)
        );
      });

      const candidate = strictMatches.length > 0 ? strictMatches : documents;
      return [...candidate].sort((a, b) => new Date(b?.createdAt || 0) - new Date(a?.createdAt || 0));
    },
    [documents, kyc?.kycId]
  );

  const canSubmit = useMemo(
    () => !loading && !checking && !kyc,
    [loading, checking, kyc]
  );

  const documentNumberLabel = useMemo(() => {
    const selected = String(form.documentType || "").toUpperCase();
    if (selected === "PAN") return "PAN Number";
    if (selected === "AADHAR") return "Aadhaar Number";
    return `${selected.replaceAll("_", " ")} Number`;
  }, [form.documentType]);

  const canUploadExtra = useMemo(
    () => {
      if (loading || checking || !kyc) return false;
      const status = String(kyc?.status || "").toUpperCase();
      const attempts = Number(kyc?.reuploadAttempts ?? 0);
      const maxAttempts = Number(kyc?.maxReuploadAttempts ?? 3);
      return status === "REJECTED" && attempts < maxAttempts;
    },
    [checking, kyc, loading]
  );

  const primaryDocType = useMemo(
    () => KYC_TO_DOCUMENT_TYPE[String(kyc?.documentType || "").toUpperCase()] || "PAN_CARD",
    [kyc?.documentType]
  );

  const requiredDocSlots = useMemo(
    () => [
      { key: primaryDocType, label: DOC_TYPE_LABELS[primaryDocType] || "Identity Document" },
      { key: "PHOTOGRAPH", label: DOC_TYPE_LABELS.PHOTOGRAPH },
      { key: "SALARY_SLIP", label: DOC_TYPE_LABELS.SALARY_SLIP },
    ],
    [primaryDocType]
  );

  const latestKycDocsByType = useMemo(() => {
    const map = {};
    kycDocuments.forEach((item) => {
      const type = String(item?.documentType || "").toUpperCase();
      if (!type) return;
      const existing = map[type];
      const currentTs = new Date(item?.uploadedAt || item?.createdAt || 0).getTime();
      const existingTs = existing ? new Date(existing?.uploadedAt || existing?.createdAt || 0).getTime() : -1;
      if (!existing || currentTs >= existingTs) {
        map[type] = item;
      }
    });
    return map;
  }, [kycDocuments]);

  const getFileError = (selectedFile) => {
    if (!selectedFile) return "Document file is required.";
    if (!ALLOWED_FILE_TYPES.includes(selectedFile.type)) {
      return "Only PDF, JPG, and PNG files are allowed.";
    }
    if (selectedFile.size > MAX_FILE_SIZE_BYTES) {
      return "File size must be 5MB or less.";
    }
    return "";
  };

  const loadKycAndDocuments = async () => {
    if (!user?.customerId) {
      setChecking(false);
      return;
    }

    setChecking(true);
    try {
      const [kycResponse, docsResponse] = await Promise.allSettled([
        getKycByCustomerId(user.customerId),
        getCustomerDocuments(user.customerId),
      ]);

      if (kycResponse.status === "fulfilled") {
        const kycPayload = extractApiData(kycResponse.value);
        setKyc(kycPayload?.kycId ? kycPayload : null);
      } else {
        setKyc(null);
      }

      if (docsResponse.status === "fulfilled") {
        const docsPayload = extractApiData(docsResponse.value);
        setDocuments(Array.isArray(docsPayload) ? docsPayload : []);
      } else {
        setDocuments([]);
      }
    } finally {
      setChecking(false);
    }
  };

  useEffect(() => {
    loadKycAndDocuments();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [user?.customerId]);

  useEffect(() => {
    return () => {
      if (docPreview.objectUrl) {
        window.URL.revokeObjectURL(docPreview.objectUrl);
      }
    };
  }, [docPreview.objectUrl]);

  const validate = () => {
    const nextErrors = {};
    const normalizedNumber = form.documentNumber.trim().toUpperCase();
    const regex = DOC_NUMBER_REGEX[form.documentType];

    if (!regex?.test(normalizedNumber)) {
      nextErrors.documentNumber = `Invalid ${form.documentType} number format.`;
    }

    if (!kyc) {
      const fileError = getFileError(file);
      const photoError = getFileError(photoFile);
      const incomeError = getFileError(incomeProofFile);
      if (fileError) nextErrors.file = fileError;
      if (photoError) nextErrors.photoFile = "Photo upload is mandatory. " + photoError;
      if (incomeError) nextErrors.incomeProofFile = "Income proof upload is mandatory. " + incomeError;
    }

    setErrors(nextErrors);
    return Object.keys(nextErrors).length === 0;
  };

  const onSubmit = async (event) => {
    event.preventDefault();
    if (!validate()) return;

    try {
      setLoading(true);
      setMessage("");

      const formData = new FormData();
      formData.append("customerId", user.customerId);
      formData.append("documentType", form.documentType);
      formData.append("documentNumber", form.documentNumber.trim().toUpperCase());
      formData.append("documentFile", file);
      formData.append("photoFile", photoFile);
      formData.append("incomeProofFile", incomeProofFile);
      await submitKycWithDocuments(formData);

      setMessage("KYC and document submitted successfully. Wait for admin verification.");
      setFile(null);
      setPhotoFile(null);
      setIncomeProofFile(null);
      await loadKycAndDocuments();
      setTimeout(() => setMessage(""), 4000);
    } catch (err) {
      setMessage(extractErrorMessage(err, "Unable to submit KYC."));
    } finally {
      setLoading(false);
    }
  };

  const uploadNewDocumentByType = async (documentType, selectedFile) => {
    const formData = new FormData();
    formData.append("file", selectedFile);
    formData.append("customerId", user.customerId);
    formData.append("documentType", documentType);
    formData.append("entityType", "KYC");
    if (kyc?.kycId) {
      formData.append("entityId", kyc.kycId);
    }
    formData.append("description", `KYC ${documentType} document`);
    await uploadDocument(formData);
  };

  const onReuploadRequiredDocument = async (documentType) => {
    const selectedFile = reuploadFiles[documentType];
    const fileError = getFileError(selectedFile);
    if (fileError) {
      setErrors((prev) => ({ ...prev, [documentType]: fileError }));
      return;
    }

    try {
      setReuploadingType(documentType);
      setMessage("");
      const existing = latestKycDocsByType[documentType];
      if (existing?.documentId) {
        await replaceDocument(existing.documentId, selectedFile);
      } else {
        await uploadNewDocumentByType(documentType, selectedFile);
      }

      setReuploadFiles((prev) => ({ ...prev, [documentType]: null }));
      setErrors((prev) => ({ ...prev, [documentType]: "" }));
      setMessage("Document re-uploaded successfully. KYC has been re-submitted for review.");
      await loadKycAndDocuments();
    } catch (err) {
      setMessage(extractErrorMessage(err, "Unable to re-upload document."));
    } finally {
      setReuploadingType("");
    }
  };

  const onDownload = async (documentRecord) => {
    try {
      setDownloadingId(documentRecord.documentId);
      const response = await downloadDocument(documentRecord.documentId, {
        userId: user.customerId,
        userRole: user.role || "CUSTOMER",
      });
      const blobType = response?.headers?.["content-type"] || documentRecord.mimeType || "application/octet-stream";
      const blob = new Blob([response.data], { type: blobType });
      const fileName = documentRecord.originalFileName || documentRecord.fileName || `document-${documentRecord.documentId}`;
      const objectUrl = window.URL.createObjectURL(blob);
      const link = document.createElement("a");
      link.href = objectUrl;
      link.download = fileName;
      document.body.appendChild(link);
      link.click();
      document.body.removeChild(link);
      window.URL.revokeObjectURL(objectUrl);
    } catch (err) {
      setMessage(extractErrorMessage(err, "Unable to download document."));
    } finally {
      setDownloadingId("");
    }
  };

  const onView = async (documentRecord) => {
    try {
      setDownloadingId(documentRecord.documentId);
      const response = await downloadDocument(documentRecord.documentId, {
        userId: user.customerId,
        userRole: user.role || "CUSTOMER",
      });
      const blobType = response?.headers?.["content-type"] || documentRecord.mimeType || "application/pdf";
      const blob = new Blob([response.data], { type: blobType });
      const objectUrl = window.URL.createObjectURL(blob);
      setDocPreview({
        open: true,
        fileName: documentRecord.originalFileName || documentRecord.fileName || `document-${documentRecord.documentId}`,
        mimeType: blobType,
        objectUrl,
      });
    } catch (err) {
      setMessage(extractErrorMessage(err, "Unable to view document."));
    } finally {
      setDownloadingId("");
    }
  };

  const closePreview = () => {
    if (docPreview.objectUrl) {
      window.URL.revokeObjectURL(docPreview.objectUrl);
    }
    setDocPreview({ open: false, fileName: "", mimeType: "", objectUrl: "" });
  };

  const renderDocPreviewModal = () => {
    if (!docPreview.open) return null;
    return (
      <div className="kycrq-modal-backdrop" onClick={closePreview}>
        <div className="kycrq-modal" onClick={(event) => event.stopPropagation()}>
          <h2>{docPreview.fileName || "Document"}</h2>
          <div className="kycrq-modal-body">
            {docPreview.mimeType.startsWith("image/") ? (
              <img src={docPreview.objectUrl} alt={docPreview.fileName || "Document"} />
            ) : (
              <iframe title={docPreview.fileName || "Document"} src={docPreview.objectUrl} />
            )}
          </div>
          <div className="kycrq-actions">
            <button onClick={closePreview}>Close</button>
          </div>
        </div>
      </div>
    );
  };

  if (checking) {
    return <div className="kycrq-page"><p className="kycrq-state">Loading KYC status...</p></div>;
  }

  if (kyc) {
    const normalizedKycStatus = String(kyc.status || "").toUpperCase();
    const kycApproved = isKycApproved(normalizedKycStatus);
    const statusClass = kycApproved ? "verified" : String(normalizedKycStatus).toLowerCase();
    return (
      <section className="kycrq-page">
        <div className="kycrq-shell">
        <header>
          <h1>KYC Status</h1>
          <p>Your KYC status controls loan application eligibility.</p>
          <div className="kycrq-actions">
            <button onClick={() => navigate(-1)}>Back</button>
          </div>
        </header>

          <div className={`kycrq-status ${statusClass}`}>
            <ShieldCheck size={20} />
            <div>
              <strong>{kyc.status}</strong>
              <p>
                {String(kyc.status).toUpperCase() === "APPROVED" || String(kyc.status).toUpperCase() === "VERIFIED"
                  ? "KYC verified. You are eligible to apply for a loan."
                  : "Loan application remains locked until admin verifies your KYC."}
              </p>
            </div>
          </div>
          {String(kyc.status).toUpperCase() === "REJECTED" ? (
            <div className="kycrq-note">
              <AlertCircle size={16} />
              <span>
                KYC was rejected. Re-upload corrected documents below to continue.
                {` Attempts used: ${Number(kyc?.reuploadAttempts ?? 0)}/${Number(kyc?.maxReuploadAttempts ?? 3)}.`}
              </span>
            </div>
          ) : null}

          <div className="kycrq-summary">
            <div><span>KYC ID</span><strong>{kyc.kycId || "-"}</strong></div>
            <div><span>Document Type</span><strong>{kyc.documentType || "-"}</strong></div>
            <div><span>Customer ID</span><strong>{kyc.customerId || "-"}</strong></div>
          </div>

          <section className="kycrq-doc-section">
            <div className="kycrq-doc-head">
              <h2>Required KYC Documents</h2>
              <p>
                {canUploadExtra
                  ? "Re-upload in the same field to replace rejected files."
                  : "Documents are locked unless KYC is rejected and attempts remain."}
              </p>
            </div>
            {requiredDocSlots.length > 0 ? (
              <div className="kycrq-doc-list">
                {requiredDocSlots.map((slot) => {
                  const item = latestKycDocsByType[slot.key];
                  return (
                  <article key={slot.key} className="kycrq-doc-card">
                    <div>
                      <strong>{slot.label}</strong>
                      <p>
                        {item
                          ? `${item.originalFileName || item.fileName || "-"} • ${item.fileSizeFormatted || "-"}`
                          : "Not uploaded yet"}
                      </p>
                    </div>
                    <div className="kycrq-doc-actions">
                      <span className={`kycrq-doc-status ${String(item?.status || "").toLowerCase()}`}>{item?.status || "MISSING"}</span>
                      {item ? (
                        <>
                          <button
                            type="button"
                            onClick={() => onView(item)}
                            disabled={downloadingId === item.documentId}
                          >
                            <Eye size={14} />
                            {downloadingId === item.documentId ? "Loading..." : "View"}
                          </button>
                          <button
                            type="button"
                            onClick={() => onDownload(item)}
                            disabled={downloadingId === item.documentId}
                          >
                            <Download size={14} />
                            {downloadingId === item.documentId ? "Downloading..." : "Download"}
                          </button>
                        </>
                      ) : null}
                    </div>
                    {canUploadExtra ? (
                      <div className="kycrq-reupload-row">
                        <input
                          type="file"
                          accept=".pdf,.jpg,.jpeg,.png"
                          onChange={(event) => {
                            setErrors((prev) => ({ ...prev, [slot.key]: "" }));
                            setReuploadFiles((prev) => ({ ...prev, [slot.key]: event.target.files?.[0] || null }));
                          }}
                        />
                        <button
                          type="button"
                          onClick={() => onReuploadRequiredDocument(slot.key)}
                          disabled={!reuploadFiles[slot.key] || Boolean(reuploadingType)}
                        >
                          <Upload size={14} />
                          {reuploadingType === slot.key ? "Uploading..." : "Re-upload"}
                        </button>
                      </div>
                    ) : null}
                    {errors[slot.key] ? <p className="kycrq-error"><AlertCircle size={14} /> {errors[slot.key]}</p> : null}
                  </article>
                  );
                })}
              </div>
            ) : <p className="kycrq-muted">No documents uploaded yet.</p>}
          </section>

          <div className="kycrq-actions">
            <button onClick={() => navigate("/user-dashboard")}>Back to Dashboard</button>
            {["APPROVED", "VERIFIED"].includes(String(kyc.status).toUpperCase()) ? <button onClick={() => navigate("/loans-menu")}>Apply Loan</button> : null}
          </div>
        </div>
        {renderDocPreviewModal()}
      </section>
    );
  }

  return (
    <section className="kycrq-page">
      <div className="kycrq-shell">
        <header>
          <h1>KYC Submission</h1>
          <p>Mandatory first step before loan application.</p>
          <div className="kycrq-actions">
            <button onClick={() => navigate(-1)}>Back</button>
          </div>
        </header>

        <div className="kycrq-note">
          <FileCheck2 size={18} />
          <span>Use valid document details. Incorrect entries can lead to rejection.</span>
        </div>

        <form className="kycrq-form" onSubmit={onSubmit}>
          <label>
            <div>Document Type <span className="kycrq-required-marker">*</span></div>
            <select
              value={form.documentType}
              onChange={(event) => setForm((prev) => ({ ...prev, documentType: event.target.value }))}
            >
              <option value="PAN">PAN</option>
              <option value="AADHAR">Aadhaar</option>
              <option value="PASSPORT">Passport</option>
              <option value="DRIVING_LICENSE">Driving License</option>
            </select>
          </label>

          <label className={errors.documentNumber ? "kycrq-field-error" : ""}>
            <div>{documentNumberLabel} <span className="kycrq-required-marker">*</span></div>
            <input
              type="text"
              placeholder="Enter document number"
              value={form.documentNumber}
              onChange={(event) => {
                setErrors((prev) => ({ ...prev, documentNumber: "" }));
                setForm((prev) => ({ ...prev, documentNumber: event.target.value }));
              }}
              required
            />
            {errors.documentNumber ? (
              <span className="kycrq-error-tip"><AlertCircle size={14} /> {errors.documentNumber}</span>
            ) : null}
          </label>

          <label className={errors.file ? "kycrq-field-error" : ""}>
            <div>Identity Document File <span className="kycrq-required-marker">*</span></div>
            <input
              type="file"
              accept=".pdf,.jpg,.jpeg,.png"
              onChange={(event) => {
                setErrors((prev) => ({ ...prev, file: "" }));
                setFile(event.target.files?.[0] || null);
              }}
              required
            />
            {errors.file ? <span className="kycrq-error-tip"><AlertCircle size={14} /> {errors.file}</span> : null}
          </label>

          <label className={errors.photoFile ? "kycrq-field-error" : ""}>
            <div>Photo Upload <span className="kycrq-required-marker">*</span></div>
            <input
              type="file"
              accept=".pdf,.jpg,.jpeg,.png"
              onChange={(event) => {
                setErrors((prev) => ({ ...prev, photoFile: "" }));
                setPhotoFile(event.target.files?.[0] || null);
              }}
              required
            />
            {errors.photoFile ? <span className="kycrq-error-tip"><AlertCircle size={14} /> {errors.photoFile}</span> : null}
          </label>

          <label className={errors.incomeProofFile ? "kycrq-field-error" : ""}>
            <div>Income Proof Upload <span className="kycrq-required-marker">*</span></div>
            <input
              type="file"
              accept=".pdf,.jpg,.jpeg,.png"
              onChange={(event) => {
                setErrors((prev) => ({ ...prev, incomeProofFile: "" }));
                setIncomeProofFile(event.target.files?.[0] || null);
              }}
              required
            />
            {errors.incomeProofFile ? <span className="kycrq-error-tip"><AlertCircle size={14} /> {errors.incomeProofFile}</span> : null}
          </label>

          {message ? <p className="kycrq-msg">{message}</p> : null}

          <button type="submit" disabled={!canSubmit}>
            {loading ? "Submitting..." : "Submit KYC"}
          </button>
        </form>
      </div>
      {renderDocPreviewModal()}
    </section>
  );
};

export default KycRequest;
