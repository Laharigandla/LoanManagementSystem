import React, { useCallback, useEffect, useState } from "react";
import '../styles/emiCalculator.css';
const LOAN_TYPE_RATES = {
  HOME_LOAN: 8.5,
  AUTO_LOAN: 9.0,
  PERSONAL_LOAN: 11.5
};

const LOAN_TENURE_CONFIG = {
  HOME_LOAN: { min: 12, max: 360 },
  AUTO_LOAN: { min: 12, max: 84 },
  PERSONAL_LOAN: { min: 12, max: 84 }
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
    { value: 'AUTO_LOAN', label: 'Vehicle Loan' },
    { value: 'PERSONAL_LOAN', label: 'Personal Loan' }
  ];

  const { min: minTenure, max: maxTenure } =
    LOAN_TENURE_CONFIG[formData.loanType];

  // Generate years dynamically (NOW works for Gold Loan too)
  const maxYears = Math.floor(maxTenure / 12);

const years =
  formData.loanType === 'GOLD_LOAN'
    ? Array.from({ length: maxYears + 1 }, (_, i) => i) // 0,1,2,3
    : Array.from({ length: maxYears }, (_, i) => i + 1);

  const selectedYears = Math.floor(formData.tenureMonths / 12);

let months;

if (formData.loanType === 'GOLD_LOAN') {
  if (selectedYears === 0) {
    // For 0 years → months start from 3
    months = Array.from({ length: 9 }, (_, i) => i + 3); // 3–11
  } else {
    // For 1+ years → allow 0–11
    months = Array.from({ length: 12 }, (_, i) => i);
  }
} else {
  months = Array.from({ length: 12 }, (_, i) => i);
}


  const handleInputChange = (e) => {
    const { name, value } = e.target;
    let parsedValue = parseFloat(value) || 0;
    if (parsedValue < 0) parsedValue = 0;

    setFormData(prev => ({
      ...prev,
      [name]: parsedValue
    }));
  };

  const handleLoanTypeChange = (loanType) => {
    const { min, max } = LOAN_TENURE_CONFIG[loanType];

    setFormData(prev => {
      let updatedTenure = prev.tenureMonths;

      if (updatedTenure < min) updatedTenure = min;
      if (updatedTenure > max) updatedTenure = max;

      return {
        ...prev,
        loanType,
        interestRate: LOAN_TYPE_RATES[loanType],
        tenureMonths: updatedTenure
      };
    });
  };

  const calculateEmi = useCallback(async () => {
    try {
      const response = await fetch('http://localhost:8080/api/emi/calculate', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(formData)
      });

      if (!response.ok) {
        throw new Error('Failed to calculate EMI');
      }

      const responseData = await response.json();

      if (responseData.success) {
        setResult(responseData.data);
      } else {
        throw new Error('Calculation failed');
      }

    } catch (err) {
      console.error("EMI calculation failed:", err);
    }
  }, [formData]);

  useEffect(() => {
    const timer = setTimeout(() => {
      calculateEmi();
    }, 500);

    return () => clearTimeout(timer);
  }, [calculateEmi]);

  const formatCurrency = (amount) => {
    return new Intl.NumberFormat('en-IN', {
      style: 'currency',
      currency: 'INR',
      maximumFractionDigits: 0
    }).format(Number(amount) || 0);
  };

  const handleTenureChange = (years, months) => {
  let newTenure = years * 12 + months;

  if (newTenure < minTenure) {
    newTenure = minTenure;
  }

  if (newTenure > maxTenure) {
    newTenure = maxTenure;
  }

  setFormData(prev => ({
    ...prev,
    tenureMonths: newTenure
  }));
};


  const loanAmountProgress =
    ((formData.loanAmount - 10000) / (10000000 - 10000)) * 100;

  const principal = Number(result?.loanAmount) || 0;
  const interest = Number(result?.totalInterestPayable) || 0;
  const total = Number(result?.totalAmountPayable) || 0;
  const monthlyEmi = Number(result?.monthlyEmi ?? result?.emi) || 0;
  const principalPercent = total > 0 ? (principal / total) * 100 : 0;

  const pieFill = `
  conic-gradient(
    var(--primary-color) 0 ${principalPercent}%,
    var(--secondary-color) ${principalPercent}% 100%
  )
`;


  return (
    <div className="emi-calculator-container">
      <div className="calculator-header">
        <h1>EMI Calculator</h1>
        <p>Calculate your loan EMI and plan your finances</p>
      </div>

      <div className="calculator-body">

        <div className="input-section">
          <h2>Loan Details</h2>

          <div className="form-group">
            <label htmlFor="loanType">Select Loan Type</label>
            <select
              id="loanType"
              className="loan-type-select"
              value={formData.loanType}
              onChange={(e) => handleLoanTypeChange(e.target.value)}
            >
              {loanTypes.map(type => (
                <option key={type.value} value={type.value}>
                  {type.label}
                </option>
              ))}
            </select>
          </div>

          <div className="form-group">
            <label>
              Loan Amount
              <span className="value-display">{formatCurrency(formData.loanAmount)}</span>
            </label>

            <input
              type="range"
              name="loanAmount"
              min="10000"
              max="10000000"
              step="50000"
              value={formData.loanAmount}
              onChange={handleInputChange}
              className="slider"
              style={{
                background: `linear-gradient(to right, var(--primary-color) ${loanAmountProgress}%, var(--border-color) ${loanAmountProgress}%)`
              }}
            />

            <input
              type="number"
              name="loanAmount"
              min="10000"
              max="10000000"
              step="10000"
              value={formData.loanAmount}
              onChange={handleInputChange}
              className="number-input"
            />
          </div>

          {/* UPDATED TENURE SECTION (Gold Loan included) */}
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
                value={Math.floor(formData.tenureMonths / 12)}
                onChange={(e) =>
                  handleTenureChange(
                    parseInt(e.target.value),
                    formData.tenureMonths % 12
                  )
                }
              >
                {years.map(year => (
                  <option key={year} value={year}>
                    {year} Year{year > 1 ? 's' : ''}
                  </option>
                ))}
              </select>

              <select
                className="tenure-select"
                value={formData.tenureMonths % 12}
                onChange={(e) =>
                  handleTenureChange(
                    Math.floor(formData.tenureMonths / 12),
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
              <span className="value-display">{formData.interestRate}%</span>
            </label>
            <div className="fixed-rate-note">
              Fixed for <strong>
                {loanTypes.find(type => type.value === formData.loanType)?.label}
              </strong>
            </div>
          </div>

        </div>
        <div className="result-section">
  <h2 className="result-heading">Monthly EMI Break</h2>

  <div className="donut-chart-wrapper">
    <div
      className="donut-chart"
      style={{ background: pieFill }}
    >
      <div className="donut-center"></div>
    </div>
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
      Your Monthly EMI is <strong>{formatCurrency(monthlyEmi)}</strong>
    </div>

  </div>
</div>

      </div>
    </div>
  );
};

export default EmiCalculator;
