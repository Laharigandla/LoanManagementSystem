import { useState } from "react";
import { createLoan } from "../services/api";
import "../styles/loanApplicationForm.css";
import { Link } from "react-router-dom";

const LoanApplicationForm = () => {
  const [formData, setFormData] = useState({
    fullName: "",
    email: "",
    loanProduct: "",
    loanAmount: "",
    loanTenure: "",
  });

  const handleChange = (e) => {
    const { name, value } = e.target;
    setFormData((prev) => ({
      ...prev,
      [name]: value,
    }));
  };

  const handleSubmit = async (e) => {
    e.preventDefault();

    const loanRequest = {
      applicationId: Date.now(),
      customerId: 1,
      approvedAmount: Number(formData.loanAmount),
      interestRate: 10.5,
      tenureMonths: Number(formData.loanTenure),
      status: "ACTIVE",
      startDate: new Date().toISOString().split("T")[0],
      endDate: new Date(
        new Date().setMonth(
          new Date().getMonth() + Number(formData.loanTenure),
        ),
      )
        .toISOString()
        .split("T")[0],
    };

    try {
      await createLoan(loanRequest);
      alert("Loan application submitted successfully");
    } catch (error) {
      console.error(error);
      alert("Failed to submit loan application");
    }
  };

  return (
    <div className="form-body">
      <form className="loan-application-form" onSubmit={handleSubmit}>
        <h1>Loan Application Form</h1>

        <div className="main-container">
          <div className="container-left">
            <div className="input-div">
              <label htmlFor="fullName">Full Name <span className="required">*</span></label>
              <input
                type="text"
                id="fullName"
                name="fullName"
                value={formData.fullName}
                onChange={handleChange}
                required
              />
            </div>

            <div className="input-div">
              <label htmlFor="email">Email <span className="required">*</span></label>
              <input
                type="email"
                id="email"
                name="email"
                value={formData.email}
                onChange={handleChange}
                required
              />
            </div>
          </div>

          <div className="container-right">
            <div className="input-div">
              <label htmlFor="loanProduct">Loan Product <span className="required">*</span></label>
              <input
                type="text"
                id="loanProduct"
                name="loanProduct"
                value={formData.loanProduct}
                onChange={handleChange}
                required
              />
            </div>

            <div className="input-div">
              <label htmlFor="loanAmount">Loan Amount <span className="required">*</span></label>
              <input
                type="number"
                id="loanAmount"
                name="loanAmount"
                value={formData.loanAmount}
                onChange={handleChange}
                required
              />
            </div>
          </div>
        </div>

        <label htmlFor="loanTenure">
          <span className="required">*</span>{" "}
          Loan Tenure: <strong>{formData.loanTenure || 6}</strong> months
        </label>

        <input
          type="range"
          name="loanTenure"
          min="6"
          max="360"
          step="1"
          className="slider"
          value={formData.loanTenure || 6}
          onChange={handleChange}
          required
        />

        <div className="tenure-range">
          <span>6</span>
          <span>45</span>
          <span>80</span>
          <span>135</span>
          <span>170</span>
          <span>225</span>
          <span>260</span>
          <span>315</span>
          <span>360</span>
        </div>

        <button type="submit" className="submit-btn">
          Submit
        </button>
      </form>
      <Link to="/" className="to-home">Back to home</Link>
    </div>
  );
};

export default LoanApplicationForm;
