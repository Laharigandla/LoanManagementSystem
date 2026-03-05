import { useEffect, useMemo, useState } from "react";
import { CheckCircle2, Search, XCircle } from "lucide-react";
import { createNotification } from "../services/notificationApi";
import {
  getAllApplicationsList,
  reviewApplication,
} from "../services/applicationApi";
import { extractApiData, extractErrorMessage, extractList } from "../utils/apiHelpers";
import { formatDateTime, pickTimestamp } from "../utils/dateTimeHelpers";
import { formatStatusLabel } from "../utils/statusFormat.js";
import { recordMatchesQuery } from "../utils/searchHelpers.js";
import AdminLayout from "../components/AdminLayout";
import AdminListPagination from "../components/AdminListPagination";
import "../styles/applicationReviewPage.css";
import "../styles/adminPagination.css";

const STATUS_FILTERS = ["ALL", "PENDING", "APPROVED", "REJECTED"];
const FIXED_RATES = {
  HOME_LOAN: 8.5,
  PERSONAL_LOAN: 13.75,
  MEDICAL_LOAN: 13.75,
  CAR_LOAN: 9.25,
  EDUCATION_LOAN: 7.9,
  BUSINESS_LOAN: 14.5,
};

const formatInr = (value) => Number(value || 0).toLocaleString("en-IN");
const getRecordTimestamp = (record) =>
  formatDateTime(pickTimestamp(record, ["updatedAt", "createdAt", "submittedAt", "reviewedDate", "approvedDate", "appliedDate"]));

const ApplicationReviewPage = () => {
  const [records, setRecords] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [query, setQuery] = useState("");
  const [statusFilter, setStatusFilter] = useState("ALL");
  const [showApproveModal, setShowApproveModal] = useState(false);
  const [showRejectModal, setShowRejectModal] = useState(false);
  const [activeRecord, setActiveRecord] = useState(null);
  const [actionLoadingId, setActionLoadingId] = useState("");
  const [page, setPage] = useState(1);
  const [pageSize, setPageSize] = useState(10);
  const [rejectReason, setRejectReason] = useState("");
  const [form, setForm] = useState({
    amount: "",
    tenure: "",
    rate: "",
    remarks: "",
  });

  const stats = useMemo(() => {
    return {
      total: records.length,
      pending: records.filter((record) => ["PENDING", "UNDER_REVIEW"].includes(record.status)).length,
      approved: records.filter((record) => record.status === "APPROVED").length,
      rejected: records.filter((record) => record.status === "REJECTED").length,
    };
  }, [records]);

  const filtered = useMemo(() => {
    const needle = query.trim().toLowerCase();
    return records.filter((record) => {
      const normalizedStatus = String(record.status || "").toUpperCase();
      const statusMatch =
        statusFilter === "ALL" ||
        (statusFilter === "PENDING" && ["PENDING", "UNDER_REVIEW"].includes(normalizedStatus)) ||
        normalizedStatus === statusFilter;
      if (!statusMatch) return false;
      return recordMatchesQuery(record, needle, [
        "id",
        "customerName",
        "customerEmail",
        "customerId",
        "status",
        "purpose",
        "requestedAmount",
        "requestedTenure",
        "appliedDate",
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

  const displayStatus = (status) =>
    String(status || "").toUpperCase() === "UNDER_REVIEW" ? "Pending" : formatStatusLabel(status);

  const loadApplications = async () => {
    try {
      setLoading(true);
      setError("");
      const response = await getAllApplicationsList();
      setRecords(extractList(extractApiData(response)));
    } catch (err) {
      setError(extractErrorMessage(err, "Unable to load applications."));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadApplications();
  }, []);

  const openApproveModal = (record) => {
    const fixedRate = FIXED_RATES[record.purpose] ?? 12;
    setActiveRecord(record);
    setForm({
      amount: record.requestedAmount || "",
      tenure: record.requestedTenure || "",
      rate: fixedRate,
      remarks: "",
    });
    setShowApproveModal(true);
  };

  const submitApproval = async () => {
    if (!activeRecord) return;
    if (!form.amount || !form.tenure || !form.rate) return;

    setActionLoadingId(activeRecord.id);
    setError("");
    try {
      await reviewApplication(activeRecord.id, {
        status: "APPROVED",
        approvedAmount: Number(form.amount),
        approvedTenure: Number(form.tenure),
        approvedInterestRate: Number(form.rate),
        remarks: form.remarks,
      });
      try {
        await createNotification({
          customerId: activeRecord.customerId,
          applicationId: activeRecord.id,
          type: "LOAN_SANCTIONED",
          title: "Loan sanctioned",
          message: "Your loan has been sanctioned.",
          priority: 2,
          actionUrl: "/user-dashboard",
          createdBy: "ADMIN",
        });
      } catch {
        // approval should succeed even if notification API call fails
      }
      setShowApproveModal(false);
      setActiveRecord(null);
      await loadApplications();
    } catch (err) {
      setError(extractErrorMessage(err, "Failed to approve application."));
    } finally {
      setActionLoadingId("");
    }
  };

  const openRejectModal = (record) => {
    setActiveRecord(record);
    setRejectReason("");
    setShowRejectModal(true);
  };

  const submitRejection = async () => {
    if (!activeRecord || !rejectReason.trim()) return;

    setActionLoadingId(activeRecord.id);
    setError("");
    try {
      await reviewApplication(activeRecord.id, {
        status: "REJECTED",
        rejectionReason: rejectReason.trim(),
      });
      try {
        await createNotification({
          customerId: activeRecord.customerId,
          applicationId: activeRecord.id,
          type: "APPLICATION_REJECTED",
          title: "Application rejected",
          message: `Loan application rejected. Reason: ${rejectReason.trim()}`,
          priority: 3,
          actionUrl: "/loan-application",
          createdBy: "ADMIN",
        });
      } catch {
        // rejection should succeed even if notification API call fails
      }
      setShowRejectModal(false);
      setActiveRecord(null);
      await loadApplications();
    } catch (err) {
      setError(extractErrorMessage(err, "Failed to reject application."));
    } finally {
      setActionLoadingId("");
    }
  };

  const pendingActions = (record) => ["PENDING", "UNDER_REVIEW"].includes(String(record.status || "").toUpperCase());

  return (
    <AdminLayout
      title="Operations Control Center"
      subtitle="Review, sanction, and decision workflows"
    >
      <section className="apr-page">
        <div className="apr-shell">
          <header className="apr-header">
            <div>
              <h1>Loan Review & Sanction</h1>
              <p>Review eligible applications, define terms, and trigger loan sanction notifications.</p>
            </div>
            <button className="apr-refresh" onClick={loadApplications} disabled={loading}>Refresh</button>
          </header>

          <div className="apr-stats">
            <article className="apr-stat"><span>Total</span><strong>{stats.total}</strong></article>
            <article className="apr-stat"><span>Pending</span><strong>{stats.pending}</strong></article>
            <article className="apr-stat"><span>Approved</span><strong>{stats.approved}</strong></article>
            <article className="apr-stat"><span>Rejected</span><strong>{stats.rejected}</strong></article>
          </div>

          <div className="apr-toolbar">
            <label className="apr-search">
              <Search size={16} />
              <input
                type="text"
                placeholder="Search by app/customer/name/email"
                value={query}
                onChange={(event) => setQuery(event.target.value)}
              />
            </label>
            <div className="apr-filters">
              {STATUS_FILTERS.map((status) => (
                <button
                  key={status}
                  className={statusFilter === status ? "active" : ""}
                  onClick={() => setStatusFilter(status)}
                >
                  {status}
                </button>
              ))}
            </div>
          </div>

          {error ? <p className="apr-banner apr-error">{error}</p> : null}
          {loading ? <p className="apr-banner">Loading applications...</p> : null}
          {!loading && !error && filtered.length === 0 ? <p className="apr-banner">No applications found.</p> : null}

          {!loading && filtered.length > 0 ? (
            <>
              <div className="apr-table-wrap">
                <table className="apr-table">
                  <thead>
                    <tr>
                      <th>Application</th>
                      <th>Customer</th>
                      <th>Requested</th>
                      <th>Tenure</th>
                      <th>Purpose</th>
                      <th>Status</th>
                      <th>Timestamp</th>
                      <th>Actions</th>
                    </tr>
                  </thead>
                  <tbody>
                    {paginatedRecords.map((record) => (
                      <tr key={record.id}>
                        <td className="mono">{record.id}</td>
                        <td>
                          <div className="apr-customer">
                            <strong>{record.customerName || "-"}</strong>
                            <span>{record.customerEmail || "-"}</span>
                          </div>
                        </td>
                        <td>Rs {formatInr(record.requestedAmount)}</td>
                        <td>{record.requestedTenure || "-"} mo</td>
                        <td><span className="apr-purpose">{record.purpose || "General"}</span></td>
                        <td><span className={`apr-status ${String(record.status).toLowerCase()}`}>{displayStatus(record.status)}</span></td>
                        <td>{getRecordTimestamp(record)}</td>
                        <td>
                          {pendingActions(record) ? (
                            <div className="apr-actions">
                              <button
                                className="approve"
                                onClick={() => openApproveModal(record)}
                                disabled={actionLoadingId === record.id}
                              >
                                <CheckCircle2 size={14} /> Sanction
                              </button>
                              <button
                                className="reject"
                                onClick={() => openRejectModal(record)}
                                disabled={actionLoadingId === record.id}
                              >
                                <XCircle size={14} /> Reject
                              </button>
                            </div>
                          ) : (
                            <span className="apr-muted">No Action Needed</span>
                          )}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>

              <div className="apr-cards">
                {paginatedRecords.map((record) => (
                  <article className="apr-card" key={record.id}>
                    <div className="apr-card-head">
                      <p className="mono">{record.id}</p>
                      <span className={`apr-status ${String(record.status).toLowerCase()}`}>{displayStatus(record.status)}</span>
                    </div>
                    <div className="apr-row"><span>Customer</span><strong>{record.customerName || "-"}</strong></div>
                    <div className="apr-row"><span>Email</span><strong>{record.customerEmail || "-"}</strong></div>
                    <div className="apr-row"><span>Requested</span><strong>Rs {formatInr(record.requestedAmount)}</strong></div>
                    <div className="apr-row"><span>Tenure</span><strong>{record.requestedTenure || "-"} mo</strong></div>
                    <div className="apr-row"><span>Purpose</span><strong>{record.purpose || "General"}</strong></div>
                    {pendingActions(record) ? (
                      <div className="apr-actions">
                        <button className="approve" onClick={() => openApproveModal(record)}>Sanction</button>
                        <button className="reject" onClick={() => openRejectModal(record)}>Reject</button>
                      </div>
                    ) : null}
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
      </section>

      {showApproveModal ? (
        <div className="apr-modal-backdrop" onClick={() => setShowApproveModal(false)}>
          <div className="apr-modal" onClick={(event) => event.stopPropagation()}>
            <h2>Sanction Loan</h2>
            <p>Define sanction terms for application <span className="mono">{activeRecord?.id}</span>.</p>
            <div className="apr-form-grid">
              <label>
                <div>
                  <div>Approved Amount <span className="required">*</span></div>
                </div>
                <input
                  type="number"
                  value={form.amount}
                  onChange={(event) => setForm((prev) => ({ ...prev, amount: event.target.value }))}
                />
              </label>
              <label>
                <div>Tenure (Months) <span className="required">*</span></div>
                <input
                  type="number"
                  value={form.tenure}
                  onChange={(event) => setForm((prev) => ({ ...prev, tenure: event.target.value }))}
                />
              </label>
              <label>
                <div>Interest Rate (%) <span className="required">*</span></div>
                <input
                  type="number"
                  value={form.rate}
                  readOnly
                />
              </label>
              <label className="full">
                Remarks
                <textarea
                  rows={3}
                  value={form.remarks}
                  onChange={(event) => setForm((prev) => ({ ...prev, remarks: event.target.value }))}
                  placeholder="Optional comments"
                />
              </label>
            </div>
            <div className="apr-modal-actions">
              <button onClick={() => setShowApproveModal(false)}>Cancel</button>
              <button className="confirm" onClick={submitApproval}>Confirm Sanction</button>
            </div>
          </div>
        </div>
      ) : null}

      {showRejectModal ? (
        <div className="apr-modal-backdrop" onClick={() => setShowRejectModal(false)}>
          <div className="apr-modal" onClick={(event) => event.stopPropagation()}>
            <h2>Reject Application</h2>
            <p>Add rejection reason for <span className="mono">{activeRecord?.id}</span>.</p>
            <textarea
              rows={4}
              value={rejectReason}
              onChange={(event) => setRejectReason(event.target.value)}
              placeholder="Reason for rejection"
            />
            <div className="apr-modal-actions">
              <button onClick={() => setShowRejectModal(false)}>Cancel</button>
              <button className="danger" onClick={submitRejection} disabled={!rejectReason.trim()}>
                Confirm Reject
              </button>
            </div>
          </div>
        </div>
      ) : null}
    </AdminLayout>
  );
};

export default ApplicationReviewPage;
