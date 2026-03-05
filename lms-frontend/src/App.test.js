import { render, screen } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import App from "./App";
import { AuthProvider } from "./context/AuthContext";

test("renders app without crashing", () => {
  render(
    <AuthProvider>
      <MemoryRouter initialEntries={["/"]}>
        <App />
      </MemoryRouter>
    </AuthProvider>
  );

  expect(screen.getByText(/Smart Banking, Simplified Loans/i)).toBeInTheDocument();
});
