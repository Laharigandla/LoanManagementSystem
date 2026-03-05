import './App.css';
import './styles/variable.css'
import Navbar from './components/Navbar'
import LandingPage from './pages/LandingPage';
import { Navigate, Route, Routes ,useLocation} from 'react-router-dom';
import ViewRequests from './pages/ViewRequests';
import LoansMenu from './pages/LoansMenu';
import CreateLoanRequest from './pages/CreateLoanRequest';
import ApplicationReviewPage from './pages/ApplicationReviewPage';
import KycRequest from './pages/KycRequest';
import CreateCustomer from './pages/CreateCustomer';
import KycOverview from './pages/KycOverview';
import VirtualAssistant from './components/VirtualAssistant';
import UserDashboard from './pages/UserDashboard';
import AdminDashboard from './pages/AdminDashboard';
import EmiCalculator from './components/EmiCalculator';
import RepaymentSchedulesPage from './pages/RepaymentSchedulesPage';
import UserTransactionsPage from "./pages/UserTransactionsPage";
import AdminDisbursementPage from "./pages/AdminDisbursementPage";
import AdminRepaymentMonitoringPage from "./pages/AdminRepaymentMonitoringPage";
import AdminAuditLogsPage from "./pages/AdminAuditLogsPage";
import Login from "./pages/Login";
import Register from "./pages/Register";
import PaymentSuccess from "./pages/PaymentSuccess";
import PaymentFailure from "./pages/PaymentFailure";
import ProtectedRoute from "./components/guards/ProtectedRoute";
import GuestOnlyRoute from "./components/guards/GuestOnlyRoute";
import KycVerifiedRoute from "./components/guards/KycVerifiedRoute";
import NotificationPopups from "./components/NotificationPopups";
import { useAuth } from "./context/AuthContext";
 
function App() {
  const location = useLocation();
  const { user } = useAuth();
  const hideNavbarRoutes = [
    "/login",
    "/register",
    "/payment-success",
    "/payment-failure",
    "/payment-cancelled",
    "/payments/success",
    "/payments/failure",
    "/payments/cancelled",
  ];
  const shouldHideNavbar = hideNavbarRoutes.includes(location.pathname);
 
  return (
    <>
      <NotificationPopups customerId={user?.role === "CUSTOMER" ? user?.customerId : ""} />
      {!shouldHideNavbar && <Navbar/>}
      {location.pathname === "/" && <VirtualAssistant />}
        <Routes>
          <Route path="/" element={<LandingPage/>}/>
          <Route path="/login" element={<GuestOnlyRoute><Login /></GuestOnlyRoute>} />
          <Route path="/register" element={<GuestOnlyRoute><Register /></GuestOnlyRoute>} />
          <Route path="/transactions" element={<ProtectedRoute roles={["CUSTOMER", "ADMIN"]}><UserTransactionsPage /></ProtectedRoute>} />
          <Route path="/user-dashboard" element={<ProtectedRoute roles={["CUSTOMER"]}><UserDashboard/></ProtectedRoute>}/>
          <Route path="/payment-success" element={<ProtectedRoute roles={["CUSTOMER"]}><PaymentSuccess /></ProtectedRoute>} />
          <Route path="/payment-failure" element={<ProtectedRoute roles={["CUSTOMER"]}><PaymentFailure /></ProtectedRoute>} />
          <Route path="/payment-cancelled" element={<ProtectedRoute roles={["CUSTOMER"]}><PaymentFailure /></ProtectedRoute>} />
          <Route path="/payments/success" element={<ProtectedRoute roles={["CUSTOMER"]}><PaymentSuccess /></ProtectedRoute>} />
          <Route path="/payments/failure" element={<ProtectedRoute roles={["CUSTOMER"]}><PaymentFailure /></ProtectedRoute>} />
          <Route path="/payments/cancelled" element={<ProtectedRoute roles={["CUSTOMER"]}><PaymentFailure /></ProtectedRoute>} />
          <Route path="/loans-menu" element={<LoansMenu/>}/>
          <Route path="/loan-application" element={<ProtectedRoute roles={["CUSTOMER"]}><KycVerifiedRoute><CreateLoanRequest/></KycVerifiedRoute></ProtectedRoute>}/>
          <Route path='/admin/portfolio' element={<ProtectedRoute roles={["ADMIN"]}><ViewRequests/></ProtectedRoute>}/>
          <Route path='/admin/loan-review' element={<ProtectedRoute roles={["ADMIN"]}><ApplicationReviewPage/></ProtectedRoute>}/>
          <Route path='/admin/disbursements' element={<ProtectedRoute roles={["ADMIN"]}><AdminDisbursementPage/></ProtectedRoute>}/>
          <Route path='/admin/repayments' element={<ProtectedRoute roles={["ADMIN"]}><AdminRepaymentMonitoringPage/></ProtectedRoute>}/>
          <Route path='/admin/audit-logs' element={<ProtectedRoute roles={["ADMIN"]}><AdminAuditLogsPage/></ProtectedRoute>}/>
          <Route path='/create-kyc' element={<ProtectedRoute roles={["CUSTOMER"]}><KycRequest/></ProtectedRoute>}/>
          <Route path='/kyc-status' element={<ProtectedRoute roles={["CUSTOMER"]}><KycRequest/></ProtectedRoute>}/>
          <Route path='/admin/kyc-review' element={<ProtectedRoute roles={["ADMIN"]}><KycOverview/></ProtectedRoute>}/>
          <Route path='/create-customer' element={<ProtectedRoute roles={["ADMIN"]}><CreateCustomer/></ProtectedRoute>}/>
          <Route path='/admin/dashboard' element={<ProtectedRoute roles={["ADMIN"]}><AdminDashboard/></ProtectedRoute>}/>
          <Route path='/emi-calculator' element={<EmiCalculator/>}/>
          <Route path='/repayment-schedule' element={<ProtectedRoute roles={["CUSTOMER"]}><RepaymentSchedulesPage/></ProtectedRoute>}/>
 
          <Route path='/admin-dashboard' element={<Navigate to='/admin/dashboard' replace />} />
          <Route path='/view-application' element={<Navigate to='/admin/portfolio' replace />} />
          <Route path='/view-requests' element={<Navigate to='/admin/loan-review' replace />} />
          <Route path='/admin-disbursements' element={<Navigate to='/admin/disbursements' replace />} />
          <Route path='/admin-repayment-monitoring' element={<Navigate to='/admin/repayments' replace />} />
          <Route path='/admin-audit-logs' element={<Navigate to='/admin/audit-logs' replace />} />
          <Route path='/kyc-overview' element={<Navigate to='/admin/kyc-review' replace />} />
        </Routes>
    </>
  );
}
 
export default App;
