import { useState } from "react";
import { createCustomer } from "../services/customerApi";
import "../styles/createCustomer.css";

const CreateCustomer = () => {
  const [form, setForm] = useState({
    name: "",
    email: "",
    phone: "",
  });

  const [errors, setErrors] = useState({});
  const [loading, setLoading] = useState(false);

  const validate = () => {
    const newErrors = {};

    // Name validation
    const nameRegex = /^[a-zA-Z\s]+$/;
    if (!form.name.trim()) {
      newErrors.name = "Name is required";
    } else if (form.name.length < 3) {
      newErrors.name = "Name must be at least 3 characters";
    } else if (!nameRegex.test(form.name)) {
      newErrors.name = "Name must contain only letters and spaces";
    }

    // Email validation
    const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
    if (!form.email) {
      newErrors.email = "Email is required";
    } else if (!emailRegex.test(form.email)) {
      newErrors.email = "Enter a valid email address (e.g., user@example.com)";
    }

    // Phone validation
    const phoneRegex = /^[6-9]\d{9}$/;
    if (!form.phone) {
      newErrors.phone = "Phone number is required";
    } else if (!phoneRegex.test(form.phone)) {
      newErrors.phone = "Phone number must be 10 digits and start with 6-9";
    }

    setErrors(newErrors);
    return Object.keys(newErrors).length === 0;
  };

  const handleChange = (e) => {
    setForm({
      ...form,
      [e.target.name]: e.target.value,
    });

    // clear error while typing
    setErrors({
      ...errors,
      [e.target.name]: "",
    });
  };

  const submit = async (e) => {
    e.preventDefault();

    if (!validate()) return;

    try {
      setLoading(true);
      const response = await createCustomer(form);
      const customerId = response?.data?.data?.customerId;
      if (customerId) {
        localStorage.setItem("customerId", customerId);
      }
      alert("Customer created successfully ");

      setForm({
        name: "",
        email: "",
        phone: "",
      });
    } catch (err) {
      alert(err.response?.data?.message || "Failed to create customer ");
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="form-body">
      <form className="loan-application-form" onSubmit={submit}>
        <h1>Register</h1>

        <div className="input-group">
          <label htmlFor="name">Customer Name</label>
          <input
            type="text"
            name="name"
            id="name"
            placeholder="Customer Name"
            value={form.name}
            onChange={handleChange}
          />
          {errors.name && <span className="error-tooltip">{errors.name}</span>}
        </div>

        <div className="input-group">
          <label htmlFor="email">Email</label>
          <input
            type="email"
            name="email"
            id="email"
            placeholder="Email"
            value={form.email}
            onChange={handleChange}
          />
          {errors.email && (
            <span className="error-tooltip">{errors.email}</span>
          )}
        </div>

        <div className="input-group">
          <label htmlFor="phone">Phone</label>
          <input
            type="text"
            name="phone"
            id="phone"
            placeholder="Phone (10 digits)"
            value={form.phone}
            onChange={handleChange}
          />
          {errors.phone && (
            <span className="error-tooltip">{errors.phone}</span>
          )}
        </div>

        <button type="submit" disabled={loading}>
          {loading ? "Creating..." : "Create"}
        </button>
      </form>
    </div>
  );
};

export default CreateCustomer;
