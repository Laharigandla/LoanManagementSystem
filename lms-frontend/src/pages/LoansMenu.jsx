import {
  Car,
  ChevronLeft,
  ChevronRight,
  DollarSign,
  Home,
} from "lucide-react";
import { useState } from "react";
import { Link } from "react-router-dom";
import EmiCalculator from "../components/EmiCalculator";
import { useAuth } from "../context/AuthContext";
import "../styles/loansMenu.css";

const LoansMenu = () => {
  const [currentSlide, setCurrentSlide] = useState(0);
  const { isAuthenticated } = useAuth();

  const getApplyPath = (path) => (isAuthenticated ? path : "/login");

  const loanProducts = [
    {
      id: 1,
      title: "Personal Loan",
      description: "Flexible personal loans for medical, travel, and lifestyle needs.",
      icon: <DollarSign size={40} />,
      rate: "Starting at 8.5%",
      period: "1-7 years",
      applyPath: "/loan-application?type=PERSONAL",
    },
    {
      id: 2,
      title: "Home Loan",
      description: "Affordable home financing with long tenure and competitive rates.",
      icon: <Home size={40} />,
      rate: "Starting at 6.5%",
      period: "5-30 years",
      applyPath: "/loan-application?type=HOME",
    },
    {
      id: 3,
      title: "Vehicle Loan",
      description: "Drive your next vehicle with simple documentation and quick approval.",
      icon: <Car size={40} />,
      rate: "Starting at 7.2%",
      period: "1-10 years",
      applyPath: "/loan-application?type=VEHICLE",
    },
  ];

  const nextSlide = () => setCurrentSlide((prev) => (prev + 1) % loanProducts.length);
  const prevSlide = () => setCurrentSlide((prev) => (prev - 1 + loanProducts.length) % loanProducts.length);

  return (
    <section className="lmn-page">
      <div className="lmn-hero">
        <div className="lmn-hero-content">
          <h1>Choose the Right Loan Product</h1>
          <p>Compare options, estimate EMI, and start your application in minutes.</p>
          <div className="lmn-hero-actions">
            <Link to={getApplyPath("/loan-application?type=HOME")}>
              <button>{isAuthenticated ? "Apply Now" : "Login to Apply"}</button>
            </Link>
            <Link to={isAuthenticated ? "/user-dashboard" : "/register"}>
              <button className="ghost">{isAuthenticated ? "Back to Dashboard" : "Register"}</button>
            </Link>
          </div>
        </div>
      </div>

      <div className="lmn-section">
        <header className="lmn-section-header">
          <h2>Loan Products</h2>
          <p>Swipe or navigate to explore loan categories.</p>
        </header>

        <div className="lmn-carousel">
          <button className="lmn-nav" onClick={prevSlide}><ChevronLeft size={20} /></button>

          <div className="lmn-stage">
            {loanProducts.map((product, index) => {
              const isActive = index === currentSlide;
              const isPrev = index === (currentSlide - 1 + loanProducts.length) % loanProducts.length;
              const isNext = index === (currentSlide + 1) % loanProducts.length;

              let cls = "lmn-slide";
              if (isActive) cls += " active";
              if (isPrev) cls += " prev";
              if (isNext) cls += " next";

              return (
                <article key={product.id} className={cls}>
                  <div className="lmn-card-icon">{product.icon}</div>
                  <h3>{product.title}</h3>
                  <p>{product.description}</p>
                  <div className="lmn-meta">
                    <div><span>Interest</span><strong>{product.rate}</strong></div>
                    <div><span>Tenure</span><strong>{product.period}</strong></div>
                  </div>
                  <Link to={getApplyPath(product.applyPath)}>
                    <button>Apply Now</button>
                  </Link>
                </article>
              );
            })}
          </div>

          <button className="lmn-nav" onClick={nextSlide}><ChevronRight size={20} /></button>
        </div>
      </div>

      <div className="lmn-emi-wrap">
        <EmiCalculator />
      </div>
    </section>
  );
};

export default LoansMenu;
