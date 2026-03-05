import { useState } from "react";
import {
  submitHomeApplication,
  submitPersonalApplication,
  submitVehicleApplication,
} from "../services/applicationApi";
import { withIdempotencyHeader } from "../utils/idempotency";

const useCreateLoan = () => {
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);

  const submitLoanApplication = async (payload, loanType = "HOME") => {
    setLoading(true);
    setError(null);

    try {
      const apiCall =
        loanType === "PERSONAL"
          ? submitPersonalApplication
          : loanType === "VEHICLE"
            ? submitVehicleApplication
            : submitHomeApplication;

      const response = await apiCall(payload, {
        headers: {
          ...withIdempotencyHeader("app"),
          "Content-Type": "application/json",
        },
      });

      return response.data;
    } catch (err) {
      const message =
        err.response?.data?.message ||
        "Failed to submit loan application";

      setError(message);

      throw err;
    } finally {
      setLoading(false);
    }
  };

  return {
    submitLoanApplication,
    loading,
    error,
  };
};

export default useCreateLoan;
