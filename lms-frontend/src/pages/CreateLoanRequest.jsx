import { useEffect, useMemo, useState } from "react";
import { useNavigate, useSearchParams } from "react-router-dom";
import { AlertCircle, CircleDollarSign, FileText, ShieldCheck } from "lucide-react";
import { useAuth } from "../context/AuthContext";
import {
  getApplicationsByCustomerId,
  submitHomeApplication,
  submitPersonalApplication,
  submitVehicleApplication,
} from "../services/applicationApi";
import { extractApiData, extractErrorMessage, extractList } from "../utils/apiHelpers";
import "../styles/createLoanRequest.css";

const LOAN_TYPES = {
  HOME: "HOME",
  PERSONAL: "PERSONAL",
  VEHICLE: "VEHICLE",
};

const EMPLOYMENT_TYPES = ["FULL_TIME", "PART_TIME", "SELF_EMPLOYED", "DAILY_WAGES"];
const IFSC_PATTERN = /^[A-Z]{4}0[A-Z0-9]{6}$/;
const TENURE_LIMITS = {
  [LOAN_TYPES.HOME]: { min: 12, max: 360 },
  [LOAN_TYPES.PERSONAL]: { min: 6, max: 84 },
  [LOAN_TYPES.VEHICLE]: { min: 12, max: 84 },
};

const initialForm = {
  requestedAmount: "",
  requestedTenure: 12,
  monthlyIncome: "",
  employmentType: "",
  employerName: "",
  creditScore: "",
  purposeDescription: "",
  propertyType: "",
  propertyCity: "",
  propertyValue: "",
  downPayment: "",
  existingMonthlyObligations: "",
  purposeCategory: "",
  vehicleType: "",
  manufacturer: "",
  model: "",
  exShowroomPrice: "",
  onRoadPrice: "",
  dealerName: "",
  accountHolderName: "",
  accountNumber: "",
  ifscCode: "",
  bankName: "",
  branchName: "",
};

const validateCommonFields = (form, errors, loanType) => {
  const limits = TENURE_LIMITS[loanType] || { min: 6, max: 360 };
  if (!form.requestedAmount || Number(form.requestedAmount) <= 0) {
    errors.requestedAmount = "Requested amount is required";
  }
  if (!form.requestedTenure || Number(form.requestedTenure) <= 0) {
    errors.requestedTenure = "Requested tenure is required";
  } else if (Number(form.requestedTenure) < limits.min || Number(form.requestedTenure) > limits.max) {
    errors.requestedTenure = `Requested tenure must be between ${limits.min} and ${limits.max} months`;
  }
  if (!form.monthlyIncome || Number(form.monthlyIncome) <= 0) {
    errors.monthlyIncome = "Monthly income is required";
  }
  if (!form.employmentType) {
    errors.employmentType = "Employment type is required";
  }
  if (!form.employerName.trim()) {
    errors.employerName = "Employer name is required";
  }
  if (!form.creditScore) {
    errors.creditScore = "Credit score is required";
  } else if (Number(form.creditScore) < 300 || Number(form.creditScore) > 900) {
    errors.creditScore = "Credit score must be between 300 and 900";
  }
  if (!form.accountHolderName.trim()) {
    errors.accountHolderName = "Account holder name is required";
  }
  if (!/^\d{9,18}$/.test(form.accountNumber || "")) {
    errors.accountNumber = "Account number must be 9 to 18 digits";
  }
  if (!IFSC_PATTERN.test((form.ifscCode || "").toUpperCase())) {
    errors.ifscCode = "IFSC format must be like HDFC0123456";
  }
  if (!form.bankName.trim()) {
    errors.bankName = "Bank name is required";
  }
  if (!form.branchName.trim()) {
    errors.branchName = "Branch name is required";
  }
};

const HomeLoanForm = ({ form, errors, onChange }) => (
  <div className="loanrq-grid">
    <label>
      <div>Requested Amount <span className="required-mark">*</span></div>
      <input type="number" value={form.requestedAmount} onChange={(e) => onChange("requestedAmount", e.target.value)} />
      {errors.requestedAmount ? <span>{errors.requestedAmount}</span> : null}
    </label>
    <label>
      <div>Property Value <span className="required-mark">*</span></div>
      <input type="number" value={form.propertyValue} onChange={(e) => onChange("propertyValue", e.target.value)} />
      {errors.propertyValue ? <span>{errors.propertyValue}</span> : null}
    </label>
    <label>
      <div>Down Payment <span className="required-mark">*</span></div>
      <input type="number" value={form.downPayment} onChange={(e) => onChange("downPayment", e.target.value)} />
      {errors.downPayment ? <span>{errors.downPayment}</span> : null}
    </label>
    <label>
      <div>Monthly Income <span className="required-mark">*</span></div>
      <input type="number" value={form.monthlyIncome} onChange={(e) => onChange("monthlyIncome", e.target.value)} />
      {errors.monthlyIncome ? <span>{errors.monthlyIncome}</span> : null}
    </label>
    <label>
      <div>Employment Type <span className="required-mark">*</span></div>
      <select value={form.employmentType} onChange={(e) => onChange("employmentType", e.target.value)}>
        <option value="">Select employment type</option>
        {EMPLOYMENT_TYPES.map((type) => (
          <option key={type} value={type}>{type}</option>
        ))}
      </select>
      {errors.employmentType ? <span>{errors.employmentType}</span> : null}
    </label>
    <label>
      <div>Employer Name <span className="required-mark">*</span></div>
      <input value={form.employerName} onChange={(e) => onChange("employerName", e.target.value)} />
      {errors.employerName ? <span>{errors.employerName}</span> : null}
    </label>
    <label>
      <div>Credit Score <span className="required-mark">*</span></div>
      <input type="number" value={form.creditScore} onChange={(e) => onChange("creditScore", e.target.value)} />
      {errors.creditScore ? <span>{errors.creditScore}</span> : null}
    </label>
    <label>
      <div>Property Type <span className="required-mark">*</span></div>
      <input value={form.propertyType} onChange={(e) => onChange("propertyType", e.target.value)} />
      {errors.propertyType ? <span>{errors.propertyType}</span> : null}
    </label>
    <label>
      <div>Property City <span className="required-mark">*</span></div>
      <input value={form.propertyCity} onChange={(e) => onChange("propertyCity", e.target.value)} />
      {errors.propertyCity ? <span>{errors.propertyCity}</span> : null}
    </label>
    <label className="loanrq-full">
      Purpose Description (optional)
      <textarea rows={2} value={form.purposeDescription} onChange={(e) => onChange("purposeDescription", e.target.value)} />
    </label>
  </div>
);

const PersonalLoanForm = ({ form, errors, onChange }) => (
  <div className="loanrq-grid">
    <label>
      <div>Requested Amount <span className="required-mark">*</span></div>
      <input type="number" value={form.requestedAmount} onChange={(e) => onChange("requestedAmount", e.target.value)} />
      {errors.requestedAmount ? <span>{errors.requestedAmount}</span> : null}
    </label>
    <label>
      <div>Monthly Income <span className="required-mark">*</span></div>
      <input type="number" value={form.monthlyIncome} onChange={(e) => onChange("monthlyIncome", e.target.value)} />
      {errors.monthlyIncome ? <span>{errors.monthlyIncome}</span> : null}
    </label>
    <label>
      <div>Existing Monthly Obligations <span className="required-mark">*</span></div>
      <input
        type="number"
        value={form.existingMonthlyObligations}
        onChange={(e) => onChange("existingMonthlyObligations", e.target.value)}
      />
      {errors.existingMonthlyObligations ? <span>{errors.existingMonthlyObligations}</span> : null}
    </label>
    <label>
      <div>Employment Type <span className="required-mark">*</span></div>
      <select value={form.employmentType} onChange={(e) => onChange("employmentType", e.target.value)}>
        <option value="">Select employment type</option>
        {EMPLOYMENT_TYPES.map((type) => (
          <option key={type} value={type}>{type}</option>
        ))}
      </select>
      {errors.employmentType ? <span>{errors.employmentType}</span> : null}
    </label>
    <label>
      <div>Employer Name <span className="required-mark">*</span></div>
      <input value={form.employerName} onChange={(e) => onChange("employerName", e.target.value)} />
      {errors.employerName ? <span>{errors.employerName}</span> : null}
    </label>
    <label>
      <div>Credit Score <span className="required-mark">*</span></div>
      <input type="number" value={form.creditScore} onChange={(e) => onChange("creditScore", e.target.value)} />
      {errors.creditScore ? <span>{errors.creditScore}</span> : null}
    </label>
    <label>
      <div>Purpose Category <span className="required-mark">*</span></div>
      <input value={form.purposeCategory} onChange={(e) => onChange("purposeCategory", e.target.value)} />
      {errors.purposeCategory ? <span>{errors.purposeCategory}</span> : null}
    </label>
    <label className="loanrq-full">
      Purpose Description (optional)
      <textarea rows={2} value={form.purposeDescription} onChange={(e) => onChange("purposeDescription", e.target.value)} />
    </label>
  </div>
);

const VehicleLoanForm = ({ form, errors, onChange }) => (
  <div className="loanrq-grid">
    <label>
      <div>Requested Amount <span className="required-mark">*</span></div>
      <input type="number" value={form.requestedAmount} onChange={(e) => onChange("requestedAmount", e.target.value)} />
      {errors.requestedAmount ? <span>{errors.requestedAmount}</span> : null}
    </label>
    <label>
      <div>On-Road Price <span className="required-mark">*</span></div>
      <input type="number" value={form.onRoadPrice} onChange={(e) => onChange("onRoadPrice", e.target.value)} />
      {errors.onRoadPrice ? <span>{errors.onRoadPrice}</span> : null}
    </label>
    <label>
      <div>Ex-Showroom Price <span className="required-mark">*</span></div>
      <input type="number" value={form.exShowroomPrice} onChange={(e) => onChange("exShowroomPrice", e.target.value)} />
      {errors.exShowroomPrice ? <span>{errors.exShowroomPrice}</span> : null}
    </label>
    <label>
      <div>Down Payment <span className="required-mark">*</span></div>
      <input type="number" value={form.downPayment} onChange={(e) => onChange("downPayment", e.target.value)} />
      {errors.downPayment ? <span>{errors.downPayment}</span> : null}
    </label>
    <label>
      <div>Monthly Income <span className="required-mark">*</span></div>
      <input type="number" value={form.monthlyIncome} onChange={(e) => onChange("monthlyIncome", e.target.value)} />
      {errors.monthlyIncome ? <span>{errors.monthlyIncome}</span> : null}
    </label>
    <label>
      <div>Employment Type <span className="required-mark">*</span></div>
      <select value={form.employmentType} onChange={(e) => onChange("employmentType", e.target.value)}>
        <option value="">Select employment type</option>
        {EMPLOYMENT_TYPES.map((type) => (
          <option key={type} value={type}>{type}</option>
        ))}
      </select>
      {errors.employmentType ? <span>{errors.employmentType}</span> : null}
    </label>
    <label>
      <div>Employer Name <span className="required-mark">*</span></div>
      <input value={form.employerName} onChange={(e) => onChange("employerName", e.target.value)} />
      {errors.employerName ? <span>{errors.employerName}</span> : null}
    </label>
    <label>
      <div>Credit Score <span className="required-mark">*</span></div>
      <input type="number" value={form.creditScore} onChange={(e) => onChange("creditScore", e.target.value)} />
      {errors.creditScore ? <span>{errors.creditScore}</span> : null}
    </label>
    <label>
      <div>Vehicle Type <span className="required-mark">*</span></div>
      <input value={form.vehicleType} onChange={(e) => onChange("vehicleType", e.target.value)} />
      {errors.vehicleType ? <span>{errors.vehicleType}</span> : null}
    </label>
    <label>
      <div>Manufacturer <span className="required-mark">*</span></div>
      <input value={form.manufacturer} onChange={(e) => onChange("manufacturer", e.target.value)} />
      {errors.manufacturer ? <span>{errors.manufacturer}</span> : null}
    </label>
    <label>
      <div>Model <span className="required-mark">*</span></div>
      <input value={form.model} onChange={(e) => onChange("model", e.target.value)} />
      {errors.model ? <span>{errors.model}</span> : null}
    </label>
    <label>
      <div>Dealer Name <span className="required-mark">*</span></div>
      <input value={form.dealerName} onChange={(e) => onChange("dealerName", e.target.value)} />
      {errors.dealerName ? <span>{errors.dealerName}</span> : null}
    </label>
    <label className="loanrq-full">
      Purpose Description (optional)
      <textarea rows={2} value={form.purposeDescription} onChange={(e) => onChange("purposeDescription", e.target.value)} />
    </label>
  </div>
);

const BankDetailsForm = ({ form, errors, onChange }) => (
  <div className="loanrq-grid">
    <label>
      <div>Account Holder Name <span className="required-mark">*</span></div>
      <input value={form.accountHolderName} onChange={(e) => onChange("accountHolderName", e.target.value)} />
      {errors.accountHolderName ? <span>{errors.accountHolderName}</span> : null}
    </label>
    <label>
      <div>Account Number <span className="required-mark">*</span></div>
      <input value={form.accountNumber} onChange={(e) => onChange("accountNumber", e.target.value.replace(/\D/g, ""))} />
      {errors.accountNumber ? <span>{errors.accountNumber}</span> : null}
    </label>
    <label>
      <div>IFSC Code <span className="required-mark">*</span></div>
      <input
        value={form.ifscCode}
        onChange={(e) => onChange("ifscCode", e.target.value.toUpperCase().trim())}
        maxLength={11}
      />
      {errors.ifscCode ? <span>{errors.ifscCode}</span> : null}
    </label>
    <label>
      <div>Bank Name <span className="required-mark">*</span></div>
      <input value={form.bankName} onChange={(e) => onChange("bankName", e.target.value)} />
      {errors.bankName ? <span>{errors.bankName}</span> : null}
    </label>
    <label>
      <div>Branch Name <span className="required-mark">*</span></div>
      <input value={form.branchName} onChange={(e) => onChange("branchName", e.target.value)} />
      {errors.branchName ? <span>{errors.branchName}</span> : null}
    </label>
  </div>
);

const CreateLoanRequest = () => {
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const { user } = useAuth();
  const [form, setForm] = useState(initialForm);
  const [loanType, setLoanType] = useState(LOAN_TYPES.HOME);
  const [errors, setErrors] = useState({});
  const [loading, setLoading] = useState(false);
  const [bootstrapping, setBootstrapping] = useState(true);
  const [message, setMessage] = useState("");
  const [hasPendingApplication, setHasPendingApplication] = useState(false);
  const tenureLimits = useMemo(() => TENURE_LIMITS[loanType] || { min: 6, max: 360 }, [loanType]);

  useEffect(() => {
    const bootstrap = async () => {
      if (!user?.customerId) {
        setBootstrapping(false);
        return;
      }
      try {
        const applicationsRes = await getApplicationsByCustomerId(user.customerId);
        const applications = extractList(extractApiData(applicationsRes));
        setHasPendingApplication(applications.some((app) => app.status === "PENDING" || app.status === "UNDER_REVIEW"));
      } finally {
        setBootstrapping(false);
      }
    };

    bootstrap();
  }, [user?.customerId]);

  useEffect(() => {
    const typeParam = (searchParams.get("type") || "").toUpperCase();
    if (typeParam === LOAN_TYPES.HOME || typeParam === LOAN_TYPES.PERSONAL || typeParam === LOAN_TYPES.VEHICLE) {
      setLoanType(typeParam);
    }
  }, [searchParams]);

  useEffect(() => {
    setForm((prev) => {
      const current = Number(prev.requestedTenure || 0);
      if (current >= tenureLimits.min && current <= tenureLimits.max) {
        return prev;
      }
      return { ...prev, requestedTenure: tenureLimits.min };
    });
  }, [tenureLimits.max, tenureLimits.min]);

  const typeTitle = useMemo(() => {
    if (loanType === LOAN_TYPES.HOME) return "Home Loan";
    if (loanType === LOAN_TYPES.PERSONAL) return "Personal Loan";
    return "Vehicle Loan";
  }, [loanType]);

  const onChange = (key, value) => {
    setForm((prev) => ({ ...prev, [key]: value }));
  };

  const validate = () => {
    const nextErrors = {};
    validateCommonFields(form, nextErrors, loanType);

    const requestedAmount = Number(form.requestedAmount || 0);
    const monthlyIncome = Number(form.monthlyIncome || 0);

    if (loanType === LOAN_TYPES.HOME) {
      const propertyValue = Number(form.propertyValue || 0);
      const downPayment = Number(form.downPayment || 0);
      if (!form.propertyType.trim()) nextErrors.propertyType = "Property type is required";
      if (!form.propertyCity.trim()) nextErrors.propertyCity = "Property city is required";
      if (!propertyValue) nextErrors.propertyValue = "Property value is required";
      if (!downPayment) nextErrors.downPayment = "Down payment is required";
      if (requestedAmount > propertyValue) {
        nextErrors.requestedAmount = "Requested amount must be less than or equal to property value";
      }
      if (propertyValue > 0 && downPayment < propertyValue * 0.1) {
        nextErrors.downPayment = "Down payment must be at least 10% of property value";
      }
    }

    if (loanType === LOAN_TYPES.PERSONAL) {
      const obligations = Number(form.existingMonthlyObligations || 0);
      if (!form.purposeCategory.trim()) nextErrors.purposeCategory = "Purpose category is required";
      if (form.existingMonthlyObligations === "") {
        nextErrors.existingMonthlyObligations = "Existing monthly obligations are required";
      }
      if (monthlyIncome > 0 && obligations > monthlyIncome * 0.6) {
        nextErrors.existingMonthlyObligations = "Obligations must be less than or equal to 60% of monthly income";
      }
    }

    if (loanType === LOAN_TYPES.VEHICLE) {
      const onRoadPrice = Number(form.onRoadPrice || 0);
      const downPayment = Number(form.downPayment || 0);
      if (!form.vehicleType.trim()) nextErrors.vehicleType = "Vehicle type is required";
      if (!form.manufacturer.trim()) nextErrors.manufacturer = "Manufacturer is required";
      if (!form.model.trim()) nextErrors.model = "Model is required";
      if (!form.exShowroomPrice || Number(form.exShowroomPrice) <= 0) nextErrors.exShowroomPrice = "Ex-showroom price is required";
      if (!onRoadPrice || onRoadPrice <= 0) nextErrors.onRoadPrice = "On-road price is required";
      if (!form.downPayment || Number(form.downPayment) <= 0) nextErrors.downPayment = "Down payment is required";
      if (!form.dealerName.trim()) nextErrors.dealerName = "Dealer name is required";
      if (requestedAmount > onRoadPrice) {
        nextErrors.requestedAmount = "Requested amount must be less than or equal to on-road price";
      }
      if (onRoadPrice > 0 && downPayment < onRoadPrice * 0.1) {
        nextErrors.downPayment = "Down payment must be at least 10% of on-road price";
      }
    }

    setErrors(nextErrors);
    return Object.keys(nextErrors).length === 0;
  };

  const buildPayload = () => {
    const commonPayload = {
      requestedAmount: Number(form.requestedAmount),
      requestedTenure: Number(form.requestedTenure),
      monthlyIncome: Number(form.monthlyIncome),
      employmentType: form.employmentType,
      employerName: form.employerName.trim(),
      creditScore: Number(form.creditScore),
      purposeDescription: form.purposeDescription.trim() || undefined,
      accountHolderName: form.accountHolderName.trim(),
      accountNumber: form.accountNumber.trim(),
      ifscCode: form.ifscCode.trim().toUpperCase(),
      bankName: form.bankName.trim(),
      branchName: form.branchName.trim(),
    };

    if (loanType === LOAN_TYPES.HOME) {
      return {
        ...commonPayload,
        propertyType: form.propertyType.trim(),
        propertyCity: form.propertyCity.trim(),
        propertyValue: Number(form.propertyValue),
        downPayment: Number(form.downPayment),
      };
    }

    if (loanType === LOAN_TYPES.PERSONAL) {
      return {
        ...commonPayload,
        existingMonthlyObligations: Number(form.existingMonthlyObligations),
        purposeCategory: form.purposeCategory.trim(),
      };
    }

    return {
      ...commonPayload,
      vehicleType: form.vehicleType.trim(),
      manufacturer: form.manufacturer.trim(),
      model: form.model.trim(),
      exShowroomPrice: Number(form.exShowroomPrice),
      onRoadPrice: Number(form.onRoadPrice),
      downPayment: Number(form.downPayment),
      dealerName: form.dealerName.trim(),
    };
  };

  const submitByType = async (payload) => {
    if (loanType === LOAN_TYPES.HOME) return submitHomeApplication(payload);
    if (loanType === LOAN_TYPES.PERSONAL) return submitPersonalApplication(payload);
    return submitVehicleApplication(payload);
  };

  const onSubmit = async (event) => {
    event.preventDefault();
    if (hasPendingApplication) {
      setMessage("You already have a pending application.");
      return;
    }
    if (!validate()) return;

    try {
      setLoading(true);
      setMessage("");
      await submitByType(buildPayload());
      setMessage("Loan application submitted successfully.");
      setTimeout(() => navigate("/user-dashboard"), 1200);
    } catch (err) {
      const code = err?.response?.data?.errorCode;
      const backendMessage = extractErrorMessage(err, "Failed to submit application.");
      setMessage(code ? `${code}: ${backendMessage}` : backendMessage);
    } finally {
      setLoading(false);
    }
  };

  if (bootstrapping) return <div className="loanrq-page"><p className="loanrq-state">Preparing form...</p></div>;

  return (
    <section className="loanrq-page">
      <div className="loanrq-shell">
        <header className="loanrq-header">
          <div>
            <h1>Loan Application</h1>
            <p>Select a loan type and submit your specific details.</p>
          </div>
          <div className="loanrq-chip"><ShieldCheck size={14} /> Secure Submission</div>
          <button type="button" onClick={() => navigate(-1)}>
            Back
          </button>
        </header>

        <div className="loanrq-type-tabs">
          <button type="button" className={loanType === LOAN_TYPES.HOME ? "active" : ""} onClick={() => setLoanType(LOAN_TYPES.HOME)}>Home Loan</button>
          <button type="button" className={loanType === LOAN_TYPES.PERSONAL ? "active" : ""} onClick={() => setLoanType(LOAN_TYPES.PERSONAL)}>Personal Loan</button>
          <button type="button" className={loanType === LOAN_TYPES.VEHICLE ? "active" : ""} onClick={() => setLoanType(LOAN_TYPES.VEHICLE)}>Vehicle Loan</button>
        </div>

        {hasPendingApplication ? (
          <div className="loanrq-banner warning">
            <AlertCircle size={15} /> You already have a pending application under review.
          </div>
        ) : null}

        <form className="loanrq-form" onSubmit={onSubmit}>
          <h2 className="loanrq-form-title">{typeTitle} Form</h2>

          {loanType === LOAN_TYPES.HOME ? <HomeLoanForm form={form} errors={errors} onChange={onChange} /> : null}
          {loanType === LOAN_TYPES.PERSONAL ? <PersonalLoanForm form={form} errors={errors} onChange={onChange} /> : null}
          {loanType === LOAN_TYPES.VEHICLE ? <VehicleLoanForm form={form} errors={errors} onChange={onChange} /> : null}

          <h3 className="loanrq-form-subtitle">Bank Account Details</h3>
          <BankDetailsForm form={form} errors={errors} onChange={onChange} />

          <div className="loanrq-tenure">
            <div>
              <div><p>Requested Tenure <span className="required-mark">*</span></p></div>
              <strong>{form.requestedTenure} months</strong>
            </div>
            <input
              type="range"
              min={tenureLimits.min}
              max={tenureLimits.max}
              step="1"
              value={form.requestedTenure}
              onChange={(e) => onChange("requestedTenure", Number(e.target.value))}
            />
            {errors.requestedTenure ? <span className="loanrq-inline-error">{errors.requestedTenure}</span> : null}
          </div>

          <div className="loanrq-highlights">
            <div><FileText size={14} /> Backend validates type-specific rules; UI pre-validates to reduce rejections</div>
            <div><CircleDollarSign size={14} /> Down payment minimum: 10% for home and vehicle loans</div>
          </div>

          {message ? <p className="loanrq-msg">{message}</p> : null}

          <div className="loanrq-actions">
            <button type="button" className="ghost" onClick={() => navigate("/user-dashboard")}>Cancel</button>
            <button type="submit" disabled={loading || hasPendingApplication}>
              {loading ? "Submitting..." : "Submit Application"}
            </button>
          </div>
        </form>
      </div>
    </section>
  );
};

export default CreateLoanRequest;


