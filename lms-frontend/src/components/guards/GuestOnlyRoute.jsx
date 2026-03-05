import { Navigate } from "react-router-dom";
import { useAuth } from "../../context/AuthContext";

const GuestOnlyRoute = ({ children }) => {
  const { isAuthenticated, user } = useAuth();

  if (isAuthenticated) {
    return <Navigate to={user?.role === "ADMIN" ? "/admin/dashboard" : "/loans-menu"} replace />;
  }

  return children;
};

export default GuestOnlyRoute;

