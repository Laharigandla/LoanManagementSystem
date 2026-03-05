import { useEffect, useMemo, useState } from "react";
import {
  approveDisbursement,
  cancelDisbursement,
  createDisbursement,
  getAllDisbursements,
  processDisbursement,
} from "../services/disbursementApi";
import { getAllLoans } from "../services/api";
import { getAllApplicationsList } from "../services/applicationApi";
import { createNotification } from "../services/notificationApi";
import { extractApiData, extractErrorMessage, extractList } from "../utils/apiHelpers";
import { formatDateTime, pickTimestamp } from "../utils/dateTimeHelpers";
import { formatStatusLabel } from "../utils/statusFormat.js";
import { recordMatchesQuery } from "../utils/searchHelpers.js";
import AdminLayout from "../components/AdminLayout";
import AdminListPagination from "../components/AdminListPagination";
import "../styles/disbursementStyles.css";
import "../styles/adminPagination.css";

const initialForm = {
  loanId: "",
  amount: "",
  mode: "NEFT",
  remarks: "",
};

const STATUS_FILTERS = ["ALL", "PENDING", "APPROVED", "DISBURSED", "FAILED", "CANCELLED"];
const formatInr = (value) => Number(value || 0).toLocaleString("en-IN");
const normalizeStatus = (value) => String(value || "").trim().toUpperCase();
const normalizeId = (value) => String(value ?? "").trim();
const getRecordTimestamp = (record) =>
  formatDateTime(pickTimestamp(record, ["updatedAt", "createdAt", "disbursedDate", "approvedDate", "requestedDate"]));
const normalizeDisbursementError = (err, fallback) => {
  const message = extractErrorMessage(err, fallback);
  if (message.includes("Loan must be in SANCTIONED status for disbursement")) {
    return message;
  }
  return message;
};

const AdminDisbursementPage = () => {
  const [loans, setLoans] = useState([]);
  const [disbursements, setDisbursements] = useState([]);
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [actionLoading, setActionLoading] = useState("");
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");
  const [query, setQuery] = useState("");
  const [statusFilter, setStatusFilter] = useState("ALL");
  const [page, setPage] = useState(1);
  const [pageSize, setPageSize] = useState(10);
  const [form, setForm] = useState(initialForm);
  const [cancelModal, setCancelModal] = useState({ open: false, record: null, reason: "" });
  const [confirmModal, setConfirmModal] = useState({ open: false, action: "", record: null });

  const sanctionedLoans = useMemo(
    () => loans.filter((loan) => normalizeStatus(loan.status) === "SANCTIONED"),
    [loans]
  );

  const selectedLoan = useMemo(
    () => sanctionedLoans.find((loan) => normalizeId(loan.loanId) === normalizeId(form.loanId)),
    [form.loanId, sanctionedLoans]
  );

  const canCreateDisbursement = useMemo(() => {
    if (!selectedLoan) return false;
    const requiredBankFields = [
      selectedLoan.accountHolderName,
      selectedLoan.accountNumber,
      selectedLoan.ifscCode,
      selectedLoan.bankName,
      selectedLoan.branchName,
    ];
    return requiredBankFields.every((value) => String(value || "").trim());
  }, [selectedLoan]);

  const stats = useMemo(() => {
    return {
      total: disbursements.length,
      pending: disbursements.filter((item) => item.status === "PENDING").length,
      approved: disbursements.filter((item) => item.status === "APPROVED").length,
      processed: disbursements.filter((item) => item.status === "DISBURSED" || item.status === "PROCESSED").length,
      failed: disbursements.filter((item) => item.status === "FAILED").length,
    };
  }, [disbursements]);

  const filtered = useMemo(() => {
    const needle = query.trim().toLowerCase();
    return disbursements.filter((record) => {
      const statusMatch = statusFilter === "ALL" || record.status === statusFilter;
      if (!statusMatch) return false;
      return recordMatchesQuery(record, needle, [
        "disbursementId",
        "loanId",
        "customerId",
        "customerName",
        "status",
        "mode",
        "amount",
        "bankName",
        "branchName",
        "requestedDate",
        "approvedDate",
        "disbursedDate",
      ]);
    });
  }, [disbursements, query, statusFilter]);

  useEffect(() => {
    setPage(1);
  }, [query, statusFilter]);

  const totalPages = Math.max(1, Math.ceil(filtered.length / pageSize));
  useEffect(() => {
    if (page > totalPages) setPage(totalPages);
  }, [page, totalPages]);

  const paginatedDisbursements = useMemo(() => {
    const start = (page - 1) * pageSize;
    return filtered.slice(start, start + pageSize);
  }, [filtered, page, pageSize]);

  const loadData = async () => {
    setLoading(true);
    setError("");
    setMessage("");
    try {
      const [loanRes, disbursementRes, applicationRes] = await Promise.all([getAllLoans(), getAllDisbursements(), getAllApplicationsList()]);
      const allLoans = extractList(extractApiData(loanRes));
      const allApplications = extractList(extractApiData(applicationRes));
      const appMap = allApplications.reduce((acc, item) => {
        const keys = [item?.id, item?.applicationId, item?.applicationID]
          .map((key) => normalizeId(key))
          .filter(Boolean);
        keys.forEach((key) => {
          acc[key] = item;
        });
        return acc;
      }, {});
      setLoans(allLoans.map((loan) => ({
        ...loan,
        loanId: loan.loanId || loan.id || "",
        status: normalizeStatus(loan.status || loan.loanStatus),
        customerName: loan.customerName || appMap[normalizeId(loan.applicationId)]?.customerName || "",
        accountHolderName: loan.accountHolderName || appMap[normalizeId(loan.applicationId)]?.accountHolderName || "",
        accountNumber: loan.accountNumber || appMap[normalizeId(loan.applicationId)]?.accountNumber || "",
        ifscCode: loan.ifscCode || appMap[normalizeId(loan.applicationId)]?.ifscCode || "",
        bankName: loan.bankName || appMap[normalizeId(loan.applicationId)]?.bankName || "",
        branchName: loan.branchName || appMap[normalizeId(loan.applicationId)]?.branchName || "",
      })));
      setDisbursements(extractList(extractApiData(disbursementRes)));
    } catch (err) {
      setError(normalizeDisbursementError(err, "Failed to load disbursement data."));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, []);

  useEffect(() => {
    if (!selectedLoan) return;
    setForm((prev) => ({ ...prev, amount: selectedLoan.approvedAmount || "" }));
  }, [selectedLoan]);

  useEffect(() => {
    if (!form.loanId) return;
    const exists = sanctionedLoans.some((loan) => normalizeId(loan.loanId) === normalizeId(form.loanId));
    if (!exists) {
      setForm((prev) => ({ ...prev, loanId: "" }));
    }
  }, [form.loanId, sanctionedLoans]);

  const handleCreate = async (event) => {
    event.preventDefault();
    if (!selectedLoan) return;

    const missingBankDetails = [
      selectedLoan.accountHolderName,
      selectedLoan.accountNumber,
      selectedLoan.ifscCode,
      selectedLoan.bankName,
      selectedLoan.branchName,
    ].some((value) => !String(value || "").trim());
    if (missingBankDetails) {
      setError("Cannot create disbursement. Bank details are missing in sanctioned loan/application.");
      return;
    }

    setSubmitting(true);
    setMessage("");
    setError("");
    try {
      const response = await createDisbursement({
        loanId: form.loanId,
        amount: Number(form.amount),
        mode: form.mode,
        remarks: form.remarks,
      });
      const created = extractApiData(response);
      try {
        await createNotification({
          customerId: selectedLoan.customerId,
          disbursementId: created?.disbursementId,
          loanId: selectedLoan.loanId,
          type: "DISBURSEMENT_PENDING",
          title: "Disbursement initiated",
          message: "Disbursement request has been created and is pending approval.",
          priority: 2,
          actionUrl: "/user-dashboard",
          createdBy: "ADMIN",
        });
      } catch {
        // disbursement creation should not fail in UI if notification fails
      }
      setMessage("Disbursement request created.");
      setForm(initialForm);
      await loadData();
    } catch (err) {
      setError(normalizeDisbursementError(err, "Failed to create disbursement."));
    } finally {
      setSubmitting(false);
    }
  };

  const handleApprove = async (record) => {
    setActionLoading(record.disbursementId);
    setError("");
    setMessage("");
    try {
      await approveDisbursement(record.disbursementId, { status: "APPROVED", remarks: "Approved by admin" });
      try {
        await createNotification({
          customerId: record.customerId,
          disbursementId: record.disbursementId,
          loanId: record.loanId,
          type: "DISBURSEMENT_APPROVED",
          title: "Disbursement approved",
          message: "Your disbursement request has been approved.",
          priority: 2,
          actionUrl: "/user-dashboard",
          createdBy: "ADMIN",
        });
      } catch {
        // approval should remain successful even if notification fails
      }
      setMessage("Disbursement approved.");
      await loadData();
    } catch (err) {
      setError(normalizeDisbursementError(err, "Unable to approve disbursement."));
    } finally {
      setActionLoading("");
    }
  };

  const handleProcess = async (record) => {
    setActionLoading(record.disbursementId);
    setError("");
    setMessage("");
    try {
      await processDisbursement(record.disbursementId);
      try {
        await createNotification({
          customerId: record.customerId,
          disbursementId: record.disbursementId,
          loanId: record.loanId,
          type: "LOAN_DISBURSED",
          title: "Loan disbursed and active",
          message: "Loan disbursed and active.",
          priority: 1,
          actionUrl: "/user-dashboard",
          createdBy: "ADMIN",
        });
      } catch {
        // processing should remain successful even if notification fails
      }
      setMessage("Disbursement processed and loan activated.");
      await loadData();
    } catch (err) {
      setError(normalizeDisbursementError(err, "Unable to process disbursement."));
    } finally {
      setActionLoading("");
    }
  };

  const submitCancel = async () => {
    const reason = cancelModal.reason.trim();
    const record = cancelModal.record;
    if (!record || !reason) return;

    setActionLoading(record.disbursementId);
    setCancelModal({ open: false, record: null, reason: "" });
    setError("");
    setMessage("");

    try {
      await cancelDisbursement(record.disbursementId, reason);
      try {
        await createNotification({
          customerId: record.customerId,
          disbursementId: record.disbursementId,
          loanId: record.loanId,
          type: "DISBURSEMENT_REJECTED",
          title: "Disbursement rejected",
          message: `Disbursement rejected. Reason: ${reason}`,
          priority: 2,
          actionUrl: "/user-dashboard",
          createdBy: "ADMIN",
        });
      } catch {
        // cancellation should remain successful even if notification fails
      }
      setMessage("Disbursement rejected.");
      await loadData();
    } catch (err) {
      setError(normalizeDisbursementError(err, "Unable to reject disbursement."));
    } finally {
      setActionLoading("");
    }
  };

  const canApprove = (status) => status === "PENDING";
  const canProcess = (status) => status === "APPROVED" || status === "FAILED";
  const canCancel = (status) => status === "PENDING" || status === "APPROVED";
  const getLoanContext = (loanId) => loans.find((loan) => normalizeId(loan.loanId) === normalizeId(loanId));
  const getActionStateLabel = (status) => {
    const normalized = String(status || "").toUpperCase();
    if (["DISBURSED", "PROCESSED", "APPROVED"].includes(normalized)) return "Approved";
    if (["CANCELLED", "REJECTED"].includes(normalized)) return "Rejected";
    return "-";
  };
  const openConfirm = (action, record) => setConfirmModal({ open: true, action, record });
  const closeConfirm = () => setConfirmModal({ open: false, action: "", record: null });
  const confirmAction = async () => {
    const { action, record } = confirmModal;
    if (!record || !action) return;
    closeConfirm();
    if (action === "approve") {
      await handleApprove(record);
      return;
    }
    if (action === "disburse") {
      await handleProcess(record);
    }
  };

  return (
    <AdminLayout
      title="Operations Control Center"
      subtitle="Disbursement creation, approval, processing, and controls"
    >
    <section className="dbv2-page">
      <div className="dbv2-shell">
        <header className="dbv2-header">
          <div>
            <h1>Disbursement Operations</h1>
            <p>Create disbursement requests for sanctioned loans and process queue actions safely.</p>
          </div>
          <button onClick={loadData} disabled={loading}>Refresh</button>
        </header>

        <div className="dbv2-stats">
          <article className="dbv2-stat"><span>Total</span><strong>{stats.total}</strong></article>
          <article className="dbv2-stat"><span>Pending</span><strong>{stats.pending}</strong></article>
          <article className="dbv2-stat"><span>Approved</span><strong>{stats.approved}</strong></article>
          <article className="dbv2-stat"><span>Processed</span><strong>{stats.processed}</strong></article>
          <article className="dbv2-stat"><span>Failed</span><strong>{stats.failed}</strong></article>
        </div>

        <form className="dbv2-form" onSubmit={handleCreate}>
          <h2>Create Disbursement</h2>
          <div className="dbv2-grid">
            <label>
              <div>Sanctioned Loan <span className="required">*</span></div>
              <select
                value={form.loanId}
                onChange={(event) => setForm((prev) => ({ ...prev, loanId: event.target.value }))}
                required
              >
                <option value="">Select sanctioned loan</option>
                {sanctionedLoans.map((loan) => (
                  <option key={loan.loanId} value={loan.loanId}>
                    {loan.loanId} - {loan.customerName || loan.customerId}
                  </option>
                ))}
              </select>
            </label>
            <label>
              <div>Amount <span className="required">*</span></div>
              <input
                type="number"
                placeholder="Amount"
                value={form.amount}
                onChange={(event) => setForm((prev) => ({ ...prev, amount: event.target.value }))}
                required
              />
            </label>
            <label>
              <div>Mode <span className="required">*</span></div>
              <select
                value={form.mode}
                onChange={(event) => setForm((prev) => ({ ...prev, mode: event.target.value }))}
                required
              >
                <option value="NEFT">NEFT</option>
                <option value="RTGS">RTGS</option>
                <option value="IMPS">IMPS</option>
                <option value="ACCOUNT_TRANSFER">ACCOUNT_TRANSFER</option>
                <option value="CHEQUE">CHEQUE</option>
                <option value="DD">DD</option>
              </select>
            </label>
            <label className="full">
              Remarks
              <textarea
                rows={2}
                placeholder="Optional internal remarks"
                value={form.remarks}
                onChange={(event) => setForm((prev) => ({ ...prev, remarks: event.target.value }))}
              />
            </label>
            {selectedLoan ? (
              <div className="dbv2-bank-preview">
                <h3>Disbursement Account Source</h3>
                <p>
                  Details are pulled from sanctioned loan application.
                </p>
                <div className="dbv2-bank-grid">
                  <div><span>Customer</span><strong>{selectedLoan.customerName || "-"} ({selectedLoan.customerId})</strong></div>
                  <div><span>Account Holder</span><strong>{selectedLoan.accountHolderName || "-"}</strong></div>
                  <div><span>Account Number</span><strong>{selectedLoan.accountNumber ? `****${String(selectedLoan.accountNumber).slice(-4)}` : "-"}</strong></div>
                  <div><span>IFSC</span><strong>{selectedLoan.ifscCode || "-"}</strong></div>
                  <div><span>Bank</span><strong>{selectedLoan.bankName || "-"}</strong></div>
                  <div><span>Branch</span><strong>{selectedLoan.branchName || "-"}</strong></div>
                </div>
              </div>
            ) : null}
          </div>
          <button type="submit" disabled={submitting || !sanctionedLoans.length || !canCreateDisbursement}>
            {submitting ? "Creating..." : "Create Disbursement"}
          </button>
        </form>

        <div className="dbv2-toolbar">
          <label className="dbv2-search">
            <input
              type="text"
              placeholder="Search by disbursement, loan, customer"
              value={query}
              onChange={(event) => setQuery(event.target.value)}
            />
          </label>
          <div className="dbv2-filters">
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

        {message ? <p className="dbv2-banner success">{message}</p> : null}
        {error ? <p className="dbv2-banner error">{error}</p> : null}
        {loading ? <p className="dbv2-banner">Loading disbursement queue...</p> : null}
        {!loading && !error && filtered.length === 0 ? <p className="dbv2-banner">No disbursements found.</p> : null}

        {!loading && filtered.length > 0 ? (
          <>
            <div className="apr-table-wrap">
              <table className="dbv2-table">
                <thead>
                  <tr>
                    <th>Disbursement</th>
                    <th>Loan</th>
                    <th>Customer</th>
                    <th>Amount</th>
                    <th>Mode</th>
                    <th>Status</th>
                    <th>Timestamp</th>
                    <th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {paginatedDisbursements.map((record) => (
                    <tr key={record.disbursementId}>
                      <td className="mono">{record.disbursementId}</td>
                      <td className="mono">{record.loanId}</td>
                      <td>
                        <div className="dbv2-customer-cell">
                          <strong>{record.customerName || getLoanContext(record.loanId)?.customerName || "-"}</strong>
                          <span>{record.customerId}</span>
                          <span>
                            {(record.bankName || getLoanContext(record.loanId)?.bankName || "-")} •
                            {(record.accountNumber || getLoanContext(record.loanId)?.accountNumber)
                              ? ` ****${String(record.accountNumber || getLoanContext(record.loanId)?.accountNumber).slice(-4)}`
                              : " -"}
                          </span>
                        </div>
                      </td>
                      <td>Rs {formatInr(record.amount)}</td>
                      <td>{record.mode || "-"}</td>
                       <td><span className={`dbv2-status ${String(record.status).toLowerCase()}`}>{formatStatusLabel(record.status)}</span></td>
                      <td>{getRecordTimestamp(record)}</td>
                      <td>
                        <div className="dbv2-actions">
                          {canApprove(record.status) ? (
                            <button
                              onClick={() => openConfirm("approve", record)}
                              disabled={actionLoading === record.disbursementId}
                            >
                              Approve
                            </button>
                          ) : null}
                          {canProcess(record.status) ? (
                            <button
                              onClick={() => openConfirm("disburse", record)}
                              disabled={actionLoading === record.disbursementId}
                            >
                              Disburse
                            </button>
                          ) : null}
                          {canCancel(record.status) ? (
                            <button
                              className="danger"
                              onClick={() => setCancelModal({ open: true, record, reason: "" })}
                              disabled={actionLoading === record.disbursementId}
                            >
                              Reject
                            </button>
                          ) : null}
                          {!canApprove(record.status) && !canProcess(record.status) && !canCancel(record.status) ? (
                            <span className="dbv2-muted">{getActionStateLabel(record.status)}</span>
                          ) : null}
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>

            <div className="dbv2-cards">
              {paginatedDisbursements.map((record) => (
                <article className="dbv2-card" key={record.disbursementId}>
                  <div className="dbv2-card-head">
                    <p className="mono">{record.disbursementId}</p>
                    <span className={`dbv2-status ${String(record.status).toLowerCase()}`}>{formatStatusLabel(record.status)}</span>
                  </div>
                  <div className="dbv2-row"><span>Loan</span><strong className="mono">{record.loanId}</strong></div>
                  <div className="dbv2-row"><span>Customer</span><strong>{record.customerName || getLoanContext(record.loanId)?.customerName || "-"}</strong></div>
                  <div className="dbv2-row"><span>Customer ID</span><strong>{record.customerId}</strong></div>
                  <div className="dbv2-row"><span>Amount</span><strong>Rs {formatInr(record.amount)}</strong></div>
                  <div className="dbv2-row"><span>Mode</span><strong>{record.mode || "-"}</strong></div>
                  <div className="dbv2-actions">
                    {canApprove(record.status) ? <button onClick={() => openConfirm("approve", record)}>Approve</button> : null}
                    {canProcess(record.status) ? <button onClick={() => openConfirm("disburse", record)}>Disburse</button> : null}
                    {canCancel(record.status) ? (
                      <button className="danger" onClick={() => setCancelModal({ open: true, record, reason: "" })}>Reject</button>
                    ) : null}
                    {!canApprove(record.status) && !canProcess(record.status) && !canCancel(record.status) ? (
                      <span className="dbv2-muted">{getActionStateLabel(record.status)}</span>
                    ) : null}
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

      {cancelModal.open ? (
        <div
          className="dbv2-modal-backdrop"
          onClick={() => setCancelModal({ open: false, record: null, reason: "" })}
        >
          <div className="dbv2-modal" onClick={(event) => event.stopPropagation()}>
            <h2>Reject Disbursement</h2>
            <p>Provide rejection reason for <span className="mono">{cancelModal.record?.disbursementId}</span>.</p>
            <textarea
              rows={4}
              value={cancelModal.reason}
              onChange={(event) => setCancelModal((prev) => ({ ...prev, reason: event.target.value }))}
              placeholder="Reason for rejection"
            />
            <div className="dbv2-modal-actions">
              <button onClick={() => setCancelModal({ open: false, record: null, reason: "" })}>Close</button>
              <button className="danger" onClick={submitCancel} disabled={!cancelModal.reason.trim()}>
                Confirm Reject
              </button>
            </div>
          </div>
        </div>
      ) : null}
      {confirmModal.open ? (
        <div className="dbv2-modal-backdrop" onClick={closeConfirm}>
          <div className="dbv2-modal" onClick={(event) => event.stopPropagation()}>
            <h2>{confirmModal.action === "approve" ? "Approve Disbursement" : "Disburse Loan"}</h2>
            <p>
              {confirmModal.action === "approve"
                ? `Confirm approval for ${confirmModal.record?.disbursementId}?`
                : `Confirm disbursement for ${confirmModal.record?.disbursementId}?`}
            </p>
            <div className="dbv2-modal-actions">
              <button onClick={closeConfirm}>Close</button>
              <button onClick={confirmAction}>
                {confirmModal.action === "approve" ? "Confirm Approve" : "Confirm Disburse"}
              </button>
            </div>
          </div>
        </div>
      ) : null}
    </section>
    </AdminLayout>
  );
};

export default AdminDisbursementPage;
