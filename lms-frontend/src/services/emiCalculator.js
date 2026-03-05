import React, { useState, useEffect } from 'react';
import '../styles/emiCalculator.css';

const LOAN_TYPE_RATES = {
  HOME_LOAN: 8.5,
  AUTO_LOAN: 9.0,
  PERSONAL_LOAN: 11.5,
  EDUCATION_LOAN: 7.8,
  BUSINESS_LOAN: 12.5,
  GOLD_LOAN: 10.2
};

const LOAN_TENURE_CONFIG = {
  HOME_LOAN: { min: 12, max: 360 },
  AUTO_LOAN: { min: 12, max: 84 },
  PERSONAL_LOAN: { min: 12, max: 84 },
  EDUCATION_LOAN: { min: 60, max: 180 },
  BUSINESS_LOAN: { min: 12, max: 180 },
  GOLD_LOAN: { min: 3, max: 36 }
};

const EmiCalculator = () => {
  const [formData, setFormData] = useState({
    loanType: 'HOME_LOAN',
    loanAmount: 500000,
    tenureMonths: 120,
    interestRate: LOAN_TYPE_RATES.HOME_LOAN
  });

  const [result, setResult] = useState(null);

  const loanTypes = [
    { value: 'HOME_LOAN', label: 'Home Loan' },
    { value: 'AUTO_LOAN', label: 'Auto Loan' },
    { value: 'PERSONAL_LOAN', label: 'Personal Loan' },
    { value: 'EDUCATION_LOAN', label: 'Education Loan' },
    { value: 'BUSINESS_LOAN', label: 'Business Loan' },
    { value: 'GOLD_LOAN', label: 'Gold Loan' }
  ];

  const { min: minTenure, max: maxTenure } =
    LOAN_TENURE_CONFIG[formData.loanType];

  /* ==============================
     YEARS + MONTHS LOGIC
  ============================== */

  const maxYears = Math.floor(maxTenure / 12);

  const years =
    formData.loanType === 'GOLD_LOAN'
      ? Array.from({ length: maxYears + 1 }, (_, i) => i)
      : Array.from({ length: maxYears }, (_, i) => i + 1);

  const selectedYears = Math.floor(formData.tenureMonths / 12);

  let months;

  if (formData.loanType === 'GOLD_LOAN') {
    if (selectedYears === 0) {
      months = Array.from({ length: 9 }, (_, i) => i + 3); // 3–11
    } else {
      months = Array.from({ length: 12 }, (_, i) => i); // 0–11
    }
  } else {
    months = Array.from({ length: 12 }, (_, i) => i);
  }

  /* ==============================
     HANDLERS
  ============================== */

  const handleLoanTypeChange = (loanType) => {
    const { min, max } = LOAN_TENURE_CONFIG[loanType];

    setFormData(prev => ({
      ...prev,
      loanType,
      interestRate: LOAN_TYPE_RATES[loanType],
      tenureMonths: Math.max(min, Math.min(prev.tenureMonths, max))
    }));
  };

  const handleInputChange = (e) => {
    const { name, value } = e.target;
    setFormData(prev => ({
      ...prev,
      [name]: parseFloat(value) || 0
    }));
  };

  const handleTenureChange = (yrs, mths) => {
    const newTenure = yrs * 12 + mths;

    if (newTenure >= minTenure && newTenure <= maxTenure) {
      setFormData(prev => ({
        ...prev,
        tenureMonths: newTenure
      }));
    }
  };

  /* ==============================
     EMI CALCULATION (Backend)
  ============================== */

  const calculateEmi = async () => {
    try {
      const response = await fetch('http://localhost:8080/api/emi/calculate', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(formData)
      });

      const data = await response.json();

      if (data.success) {
        setResult(data.data);
      }
    } catch (error) {
      console.error("EMI Calculation Failed:", error);
    }
  };

  useEffect(() => {
    const timer = setTimeout(() => {
      calculateEmi();
    }, 400);

    return () => clearTimeout(timer);
  }, [formData]);

  /* ==============================
     FORMATTER
  ============================== */

  const formatCurrency = (amount) => {
    return new Intl.NumberFormat('en-IN', {
      style: 'currency',
      currency: 'INR',
      maximumFractionDigits: 0
    }).format(Number(amount) || 0);
  };

  /* ==============================
     DONUT LOGIC
  ============================== */

  const principal = Number(result?.loanAmount) || 0;
  const interest = Number(result?.totalInterestPayable) || 0;
  const total = Number(result?.totalAmountPayable) || 0;

  const principalPercent = total > 0 ? (principal / total) * 100 : 0;

  const pieFill = `
    conic-gradient(
      var(--primary-color) 0 ${principalPercent}%,
      var(--secondary-color) ${principalPercent}% 100%
    )
  `;

  /* ==============================
     JSX
  ============================== */

  return (
    <div className="emi-calculator-container">

      <div className="calculator-header">
        <h1>EMI Calculator</h1>
        <p>Calculate your loan EMI and plan your finances</p>
      </div>

      <div className="calculator-body">

        {/* LEFT SIDE */}
        <div className="input-section">
          <h2>Loan Details</h2>

          <div className="form-group">
            <label>Select Loan Type</label>
            <div className="loan-type-grid">
              {loanTypes.map(type => (
                <button
                  key={type.value}
                  className={`loan-type-btn ${formData.loanType === type.value ? 'active' : ''}`}
                  onClick={() => handleLoanTypeChange(type.value)}
                >
                  {type.label}
                </button>
              ))}
            </div>
          </div>

          <div className="form-group">
            <label>
              Loan Amount
              <span className="value-display">
                {formatCurrency(formData.loanAmount)}
              </span>
            </label>

            <input
              type="range"
              name="loanAmount"
              min="10000"
              max="10000000"
              step="10000"
              value={formData.loanAmount}
              onChange={handleInputChange}
              className="slider"
            />

            <input
              type="number"
              name="loanAmount"
              value={formData.loanAmount}
              onChange={handleInputChange}
              className="number-input"
            />
          </div>

          <div className="form-group">
            <label>
              Loan Tenure
              <span className="value-display">
                {formData.tenureMonths} months ({(formData.tenureMonths / 12).toFixed(2)} years)
              </span>
            </label>

            <div className="tenure-dropdowns">
              <select
                className="tenure-select"
                value={selectedYears}
                onChange={(e) =>
                  handleTenureChange(
                    parseInt(e.target.value),
                    formData.tenureMonths % 12
                  )
                }
              >
                {years.map(year => (
                  <option key={year} value={year}>
                    {year} Year{year !== 1 ? 's' : ''}
                  </option>
                ))}
              </select>

              <select
                className="tenure-select"
                value={formData.tenureMonths % 12}
                onChange={(e) =>
                  handleTenureChange(
                    selectedYears,
                    parseInt(e.target.value)
                  )
                }
              >
                {months.map(month => (
                  <option key={month} value={month}>
                    {month} Month{month !== 1 ? 's' : ''}
                  </option>
                ))}
              </select>
            </div>
          </div>

          <div className="form-group">
            <label>
              Interest Rate
              <span className="value-display">
                {formData.interestRate}%
              </span>
            </label>
          </div>
        </div>

        {/* RIGHT SIDE */}
        <div className="result-section">
          <h2>EMI Breakdown</h2>

          <div className="donut-chart-wrapper">
            <div
              className="donut-chart"
              style={{ background: pieFill }}
            />
          </div>

          <div className="result-details">

            <div className="detail-item">
              <span className="color-box principal"></span>
              <div>
                <p>Principal Amount</p>
                <h3>{formatCurrency(principal)}</h3>
              </div>
            </div>

            <div className="detail-item">
              <span className="color-box interest"></span>
              <div>
                <p>Interest Payable</p>
                <h3>{formatCurrency(interest)}</h3>
              </div>
            </div>

            <div className="total-payment">
              <p>Total Payment</p>
              <h2>{formatCurrency(total)}</h2>
            </div>

            <div className="emi-highlight">
              Your Monthly EMI is{" "}
              <strong>{formatCurrency(result?.monthlyEmi)}</strong>
            </div>

          </div>
        </div>

      </div>
    </div>
  );
};

export default EmiCalculator;
