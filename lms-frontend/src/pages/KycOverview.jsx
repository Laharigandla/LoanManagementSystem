import { useEffect, useMemo, useState } from "react";
import { Download, Eye, FileText, Search } from "lucide-react";
import { useAuth } from "../context/AuthContext";
import { downloadDocument, getCustomerDocuments, verifyDocument } from "../services/documentApi";
import { getCustomerById } from "../services/customerApi";
import { getAllKycs, updateKycStatus } from "../services/kycApi";
import { extractApiData, extractErrorMessage, extractList } from "../utils/apiHelpers";
import { formatDateTime, pickTimestamp } from "../utils/dateTimeHelpers";
import { formatStatusLabel } from "../utils/statusFormat.js";
import { recordMatchesQuery } from "../utils/searchHelpers.js";
import AdminLayout from "../components/AdminLayout";
import AdminListPagination from "../components/AdminListPagination";
import "../styles/kycOverview.css";
import "../styles/adminPagination.css";

const FILTERS = ["ALL", "SUBMITTED", "UNDER_REVIEW", "APPROVED", "REJECTED"];
const getRecordTimestamp = (record) =>
  formatDateTime(pickTimestamp(record, ["verifiedAt", "updatedAt", "createdAt", "submittedAt"]));

const KycOverview = () => {
  const { user } = useAuth();
  const [records, setRecords] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [query, setQuery] = useState("");
  const [statusFilter, setStatusFilter] = useState("ALL");
  const [actionLoadingId, setActionLoadingId] = useState("");
  const [page, setPage] = useState(1);
  const [pageSize, setPageSize] = useState(10);
  const [rejectModal, setRejectModal] = useState({ open: false, record: null, reason: "" });

  const [docModal, setDocModal] = useState({ open: false, record: null });
  const [documents, setDocuments] = useState([]);
  const [docsLoading, setDocsLoading] = useState(false);
  const [docActionLoadingId, setDocActionLoadingId] = useState("");
  const [docRejectModal, setDocRejectModal] = useState({ open: false, document: null, reason: "" });
  const [docPreview, setDocPreview] = useState({ open: false, fileName: "", mimeType: "", objectUrl: "" });

  const stats = useMemo(() => {
    return {
      total: records.length,
      pending: records.filter((item) => ["SUBMITTED", "UNDER_REVIEW", "PENDING"].includes(String(item.status || "").toUpperCase())).length,
      verified: records.filter((item) => ["APPROVED", "VERIFIED"].includes(String(item.status || "").toUpperCase())).length,
      rejected: records.filter((item) => item.status === "REJECTED").length,
    };
  }, [records]);

  const filtered = useMemo(() => {
    const needle = query.trim().toLowerCase();
    return records.filter((record) => {
      const normalizedStatus = String(record.status || "").toUpperCase();
      const statusMatch =
        statusFilter === "ALL" ||
        (statusFilter === "SUBMITTED" && ["SUBMITTED", "PENDING"].includes(normalizedStatus)) ||
        normalizedStatus === statusFilter;
      if (!statusMatch) return false;
      return recordMatchesQuery(record, needle, [
        "kycId",
        "customerId",
        "customerName",
        "documentType",
        "documentNumber",
        "status",
        "createdAt",
        "updatedAt",
        "submittedAt",
      ]);
    });
  }, [query, records, statusFilter]);

  useEffect(() => {
    setPage(1);
  }, [query, statusFilter]);

  const totalPages = Math.max(1, Math.ceil(filtered.length / pageSize));
  useEffect(() => {
    if (page > totalPages) setPage(totalPages);
  }, [page, totalPages]);

  const paginatedRecords = useMemo(() => {
    const start = (page - 1) * pageSize;
    return filtered.slice(start, start + pageSize);
  }, [filtered, page, pageSize]);

  const kycDocs = useMemo(
    () =>
      documents.filter((item) => {
        const category = String(item.category || "").toUpperCase();
        const entityType = String(item.entityType || "").toUpperCase();
        return category === "KYC" || entityType === "KYC";
      }),
    [documents]
  );

  const latestKycDocs = useMemo(() => {
    const byType = {};
    kycDocs.forEach((item) => {
      const type = String(item?.documentType || "").toUpperCase();
      if (!type) return;
      const existing = byType[type];
      const currentTs = new Date(item?.uploadedAt || item?.createdAt || 0).getTime();
      const existingTs = existing ? new Date(existing?.uploadedAt || existing?.createdAt || 0).getTime() : -1;
      if (!existing || currentTs >= existingTs) {
        byType[type] = item;
      }
    });
    return Object.values(byType);
  }, [kycDocs]);

  const allKycDocsVerified = useMemo(
    () =>
      latestKycDocs.length > 0 &&
      latestKycDocs.every((item) => String(item.status || "").toUpperCase() === "VERIFIED"),
    [latestKycDocs]
  );

  useEffect(() => {
    return () => {
      if (docPreview.objectUrl) {
        window.URL.revokeObjectURL(docPreview.objectUrl);
      }
    };
  }, [docPreview.objectUrl]);

  const loadKycs = async () => {
    setLoading(true);
    setError("");
    try {
      const response = await getAllKycs();
      const list = extractList(extractApiData(response));
      const missingNameIds = [...new Set(
        list
          .filter((item) => !String(item.customerName || "").trim() && item.customerId)
          .map((item) => item.customerId)
      )];

      let customerNameMap = {};
      if (missingNameIds.length) {
        const customerRows = await Promise.allSettled(missingNameIds.map((id) => getCustomerById(id)));
        customerRows.forEach((row, idx) => {
          if (row.status !== "fulfilled") return;
          const payload = extractApiData(row.value);
          customerNameMap[missingNameIds[idx]] = payload?.name || "";
        });
      }

      setRecords(
        list.map((item) => ({
          ...item,
          customerName: item.customerName || customerNameMap[item.customerId] || "-",
        }))
      );
    } catch (err) {
      setError(extractErrorMessage(err, "Failed to load KYC requests."));
      setRecords([]);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadKycs();
  }, []);

  const updateStatus = async (record, status) => {
    setActionLoadingId(record.kycId);
    setError("");
    try {
      await updateKycStatus(record.kycId, status);
      await loadKycs();
      setDocModal({ open: false, record: null });
    } catch (err) {
      setError(extractErrorMessage(err, "Failed to update KYC status."));
    } finally {
      setActionLoadingId("");
    }
  };

  const onRejectSubmit = async () => {
    const reason = rejectModal.reason.trim();
    if (!rejectModal.record || !reason) return;
    const target = rejectModal.record;
    setRejectModal({ open: false, record: null, reason: "" });
    await updateStatus(target, "REJECTED");
  };

  const openDocumentModal = async (record) => {
    setDocModal({ open: true, record });
    setDocsLoading(true);
    setError("");
    try {
      const response = await getCustomerDocuments(record.customerId);
      const payload = extractApiData(response);
      setDocuments(Array.isArray(payload) ? payload : []);
    } catch (err) {
      setError(extractErrorMessage(err, "Unable to load customer documents."));
      setDocuments([]);
    } finally {
      setDocsLoading(false);
    }
  };

  const onDownloadDocument = async (documentRecord) => {
    try {
      setDocActionLoadingId(documentRecord.documentId);
      const response = await downloadDocument(documentRecord.documentId, {
        userId: user?.customerId || "ADMIN",
        userRole: user?.role || "ADMIN",
      });
      const blobType = response?.headers?.["content-type"] || documentRecord.mimeType || "application/octet-stream";
      const blob = new Blob([response.data], { type: blobType });
      const fileName = documentRecord.originalFileName || documentRecord.fileName || `document-${documentRecord.documentId}`;
      const objectUrl = window.URL.createObjectURL(blob);
      const link = window.document.createElement("a");
      link.href = objectUrl;
      link.download = fileName;
      window.document.body.appendChild(link);
      link.click();
      window.document.body.removeChild(link);
      window.URL.revokeObjectURL(objectUrl);
    } catch (err) {
      setError(extractErrorMessage(err, "Unable to download document."));
    } finally {
      setDocActionLoadingId("");
    }
  };

  const onViewDocument = async (documentRecord) => {
    try {
      setDocActionLoadingId(documentRecord.documentId);
      const response = await downloadDocument(documentRecord.documentId, {
        userId: user?.customerId || "ADMIN",
        userRole: user?.role || "ADMIN",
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
      setError(extractErrorMessage(err, "Unable to view document."));
    } finally {
      setDocActionLoadingId("");
    }
  };

  const closeDocPreview = () => {
    if (docPreview.objectUrl) {
      window.URL.revokeObjectURL(docPreview.objectUrl);
    }
    setDocPreview({ open: false, fileName: "", mimeType: "", objectUrl: "" });
  };

  const updateDocumentStatus = async (documentRecord, status, rejectionReason = "") => {
    if (!docModal.record) return;
    setDocActionLoadingId(documentRecord.documentId);
    setError("");
    try {
      await verifyDocument(documentRecord.documentId, {
        status,
        remarks: status === "VERIFIED" ? "Verified during KYC review." : "Rejected during KYC review.",
        rejectionReason: status === "REJECTED" ? rejectionReason : "",
      });
      await openDocumentModal(docModal.record);
    } catch (err) {
      setError(extractErrorMessage(err, "Unable to update document status."));
    } finally {
      setDocActionLoadingId("");
    }
  };

  const onRejectDocumentSubmit = async () => {
    const reason = docRejectModal.reason.trim();
    if (!reason || !docRejectModal.document) return;
    const targetDoc = docRejectModal.document;
    setDocRejectModal({ open: false, document: null, reason: "" });
    await updateDocumentStatus(targetDoc, "REJECTED", reason);
  };

  return (
    <AdminLayout
      title="Operations Control Center"
      subtitle="KYC verification and document review"
    >
    <section className="kycv2-page">
      <div className="kycv2-shell">
        <header className="kycv2-header">
          <div>
            <h1>KYC Review Console</h1>
            <p>Verify customer documents first, then complete KYC approval confidently.</p>
          </div>
          <button className="kycv2-refresh" onClick={loadKycs} disabled={loading}>Refresh</button>
        </header>

        <div className="kycv2-stats">
          <article className="kycv2-stat"><span>Total</span><strong>{stats.total}</strong></article>
          <article className="kycv2-stat"><span>Pending</span><strong>{stats.pending}</strong></article>
          <article className="kycv2-stat"><span>Verified</span><strong>{stats.verified}</strong></article>
          <article className="kycv2-stat"><span>Rejected</span><strong>{stats.rejected}</strong></article>
        </div>

        <div className="kycv2-toolbar">
          <label className="kycv2-search">
            <Search size={16} />
            <input
              type="text"
              placeholder="Search by KYC ID, customer ID, name, document"
              value={query}
              onChange={(event) => setQuery(event.target.value)}
            />
          </label>
          <div className="kycv2-filters">
            {FILTERS.map((item) => (
              <button
                key={item}
                className={statusFilter === item ? "active" : ""}
                onClick={() => setStatusFilter(item)}
              >
                {item}
              </button>
            ))}
          </div>
        </div>

        {error ? <p className="kycv2-banner kycv2-error">{error}</p> : null}
        {loading ? <p className="kycv2-banner">Loading KYC requests...</p> : null}
        {!loading && !error && filtered.length === 0 ? <p className="kycv2-banner">No KYC records found.</p> : null}

        {!loading && filtered.length > 0 ? (
          <>
            <div className="kycv2-table-wrap">
              <table className="kycv2-table">
                <thead>
                  <tr>
                    <th>KYC ID</th>
                    <th>Customer ID</th>
                    <th>Customer Name</th>
                    <th>KYC Type</th>
                    <th>Status</th>
                    <th>Timestamp</th>
                    <th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {paginatedRecords.map((record) => (
                    <tr key={record.kycId}>
                      <td className="mono">{record.kycId}</td>
                      <td>{record.customerId}</td>
                      <td>{record.customerName || "-"}</td>
                      <td>{record.documentType || "-"}</td>
                      <td><span className={`kycv2-status ${String(record.status).toLowerCase()}`}>{formatStatusLabel(record.status)}</span></td>
                      <td>{getRecordTimestamp(record)}</td>
                      <td>
                        <div className="kycv2-actions">
                          <button
                            className="docs"
                            onClick={() => openDocumentModal(record)}
                            disabled={actionLoadingId === record.kycId}
                          >
                            <FileText size={14} /> Docs
                          </button>
                          {["SUBMITTED", "UNDER_REVIEW", "PENDING"].includes(String(record.status || "").toUpperCase()) ? <span className="kycv2-muted">Review docs to decide</span> : <span className="kycv2-muted">No Action Needed</span>}
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>

            <div className="kycv2-cards">
              {paginatedRecords.map((record) => (
                <article className="kycv2-card" key={record.kycId}>
                  <div className="kycv2-card-head">
                    <p className="mono">{record.kycId}</p>
                    <span className={`kycv2-status ${String(record.status).toLowerCase()}`}>{formatStatusLabel(record.status)}</span>
                  </div>
                  <div className="kycv2-row"><span>Customer ID</span><strong>{record.customerId}</strong></div>
                  <div className="kycv2-row"><span>Customer Name</span><strong>{record.customerName || "-"}</strong></div>
                  <div className="kycv2-row"><span>KYC Type</span><strong>{record.documentType || "-"}</strong></div>
                  <div className="kycv2-actions">
                    <button className="docs" onClick={() => openDocumentModal(record)}>Docs</button>
                    {["SUBMITTED", "UNDER_REVIEW", "PENDING"].includes(String(record.status || "").toUpperCase()) ? <span className="kycv2-muted">Review docs to decide</span> : <span className="kycv2-muted">No Action Needed</span>}
                  </div>
                </article>
              ))}
            </div>
            <AdminListPagination
              totalItems={filtered.length}
              page={page}
              pageSize={pageSize}
              onPageChange={setPage}
              onPageSizeChange={(next) => {
                setPageSize(next);
                setPage(1);
              }}
            />
          </>
        ) : null}
      </div>

      {rejectModal.open ? (
        <div className="kycv2-modal-backdrop">
          <div className="kycv2-modal">
            <h2>Reject KYC</h2>
            <p>Provide a clear reason. This will be sent as a customer notification.</p>
            <textarea
              rows={4}
              placeholder="Reason for rejection"
              value={rejectModal.reason}
              onChange={(event) => setRejectModal((prev) => ({ ...prev, reason: event.target.value }))}
            />
            <div className="kycv2-modal-actions">
              <button onClick={() => setRejectModal({ open: false, record: null, reason: "" })}>Cancel</button>
              <button className="danger" onClick={onRejectSubmit} disabled={!rejectModal.reason.trim()}>
                Confirm Reject
              </button>
            </div>
          </div>
        </div>
      ) : null}

      {docModal.open ? (
        <div className="kycv2-modal-backdrop">
          <div className="kycv2-modal kycv2-doc-modal">
            <h2>Customer Documents</h2>
            <p>
              {docModal.record?.customerName || "-"} ({docModal.record?.customerId || "-"})
            </p>
            {docsLoading ? <p className="kycv2-banner">Loading documents...</p> : null}
            {!docsLoading && latestKycDocs.length === 0 ? (
              <p className="kycv2-banner">No KYC documents uploaded by this customer.</p>
            ) : null}
            {!docsLoading && latestKycDocs.length > 0 ? (
              <div className="kycv2-doc-list">
                {latestKycDocs.map((item) => (
                  <article className="kycv2-doc-item" key={item.documentId}>
                    <div>
                      <strong>{item.originalFileName || item.fileName || "-"}</strong>
                      <p>{item.documentType || "OTHER"} • {item.fileSizeFormatted || "-"} • {item.status || "UPLOADED"}</p>
                    </div>
                    <div className="kycv2-doc-actions">
                      <button
                        className="docs"
                        onClick={() => onViewDocument(item)}
                        disabled={docActionLoadingId === item.documentId}
                      >
                        <Eye size={14} />
                        {docActionLoadingId === item.documentId ? "Loading..." : "View"}
                      </button>
                      <button
                        className="docs"
                        onClick={() => onDownloadDocument(item)}
                        disabled={docActionLoadingId === item.documentId}
                      >
                        <Download size={14} />
                        {docActionLoadingId === item.documentId ? "Loading..." : "Download"}
                      </button>
                      {String(item.status).toUpperCase() !== "VERIFIED" ? (
                        <>
                          <button
                            className="approve"
                            onClick={() => updateDocumentStatus(item, "VERIFIED")}
                            disabled={docActionLoadingId === item.documentId}
                          >
                            Verify
                          </button>
                          <button
                            className="reject"
                            onClick={() => setDocRejectModal({ open: true, document: item, reason: "" })}
                            disabled={docActionLoadingId === item.documentId}
                          >
                            Reject
                          </button>
                        </>
                      ) : null}
                    </div>
                  </article>
                ))}
              </div>
            ) : null}
            <div className="kycv2-doc-note">
              {!["APPROVED", "VERIFIED"].includes(String(docModal.record?.status || "").toUpperCase()) && !allKycDocsVerified
                ? "Approve KYC is enabled only after every uploaded KYC document is verified."
                : "Documents reviewed. You can proceed with KYC decision."}
            </div>
            <div className="kycv2-modal-actions">
              <button onClick={() => setDocModal({ open: false, record: null })}>Close</button>
              {!["APPROVED", "VERIFIED"].includes(String(docModal.record?.status || "").toUpperCase()) ? (
                <>
                  <button
                    className="danger"
                    onClick={() => setRejectModal({ open: true, record: docModal.record, reason: "" })}
                  >
                    Reject KYC
                  </button>
                  <button
                    className="approve-cta"
                    onClick={() => updateStatus(docModal.record, "APPROVED")}
                    disabled={!allKycDocsVerified || actionLoadingId === docModal.record.kycId}
                  >
                    Approve KYC
                  </button>
                </>
              ) : null}
            </div>
          </div>
        </div>
      ) : null}

      {docPreview.open ? (
        <div className="kycv2-modal-backdrop">
          <div className="kycv2-modal kycv2-view-modal">
            <div className="kycv2-view-head">
              <h2>View Document</h2>
              <p>{docPreview.fileName || "-"}</p>
            </div>
            <div className="kycv2-view-body">
              {docPreview.mimeType.startsWith("image/") ? (
                <img src={docPreview.objectUrl} alt={docPreview.fileName || "Document preview"} />
              ) : (
                <iframe title={docPreview.fileName || "Document preview"} src={docPreview.objectUrl} />
              )}
            </div>
            <div className="kycv2-modal-actions">
              <button onClick={closeDocPreview}>Close</button>
            </div>
          </div>
        </div>
      ) : null}

      {docRejectModal.open ? (
        <div className="kycv2-modal-backdrop">
          <div className="kycv2-modal">
            <h2>Reject Document</h2>
            <p>Add a reason for rejection. This will be visible to the customer.</p>
            <textarea
              rows={4}
              placeholder="Reason for document rejection"
              value={docRejectModal.reason}
              onChange={(event) => setDocRejectModal((prev) => ({ ...prev, reason: event.target.value }))}
            />
            <div className="kycv2-modal-actions">
              <button onClick={() => setDocRejectModal({ open: false, document: null, reason: "" })}>Cancel</button>
              <button className="danger" onClick={onRejectDocumentSubmit} disabled={!docRejectModal.reason.trim()}>
                Confirm Reject
              </button>
            </div>
          </div>
        </div>
      ) : null}
    </section>
    </AdminLayout>
  );
};

export default KycOverview;
