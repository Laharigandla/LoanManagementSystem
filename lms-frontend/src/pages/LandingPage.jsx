import { Instagram, Mail, Send, Youtube, ChevronDown } from "lucide-react";
import FeatureContainer from "../components/FeatureContainer";
import FeatureContainerLeft from "../components/FeatureContainerLeft";
import "../styles/landingPage.css";
import { Link, useNavigate } from "react-router-dom";
import { useState } from "react";

const LandingPage = () => {
  const [openFaq, setOpenFaq] = useState(null);
  const navigate = useNavigate();

  const faqs = [
    {
      id: 1,
      question: "What types of loans do you offer?",
      answer: "We offer a comprehensive range of loans including Personal Loans, Home Loans, Auto Loans, Education Loans, and Business Loans. Each loan type comes with flexible repayment options and competitive interest rates tailored to meet your specific financial needs."
    },
    {
      id: 2,
      question: "How long does the loan approval process take?",
      answer: "Our streamlined digital process typically takes 24-48 hours for approval. Once you submit your application with all required documents, our team reviews it promptly. In many cases, pre-approved customers can receive approval within a few hours."
    },
    {
      id: 3,
      question: "What documents are required for a loan application?",
      answer: "Basic requirements include government-issued ID, proof of income (salary slips or bank statements), address proof, and employment verification. Additional documents may be required based on the loan type and amount. Our system will guide you through the exact requirements during application."
    },
    {
      id: 4,
      question: "Can I prepay my loan without penalties?",
      answer: "Yes! We offer flexible prepayment options with minimal or no penalties on most loan products. You can make partial prepayments or settle your entire loan early, helping you save on interest costs. Check your specific loan terms for details."
    },
    {
      id: 5,
      question: "What is the minimum credit score required?",
      answer: "While we consider applications from all credit profiles, a credit score of 650 or above generally qualifies for our best interest rates. However, we evaluate multiple factors including income stability, employment history, and debt-to-income ratio to make fair lending decisions."
    },
    {
      id: 6,
      question: "How can I track my loan application status?",
      answer: "You can track your application in real-time through our mobile app or web portal. Simply log in with your credentials to view the current status, pending requirements, and estimated approval timeline. You'll also receive SMS and email notifications at each stage."
    }
  ];

  const toggleFaq = (id) => {
    setOpenFaq(openFaq === id ? null : id);
  };

  return (
    <>
      <div className="body landing-root">
        <section className="hero-section">
          <div className="hero-content-wrapper">
            <div className="hero-text-content">
              <h1 className="hero-text">Smart Banking, Simplified Loans</h1>
              <p className="hero-description">
                Experience seamless loan management with instant approvals, 
                competitive rates, and 24/7 digital access to your finances.
              </p>
              <div className="hero-actions">
                <Link to="/register">
                  <button className="hero-cta">Get Started Today</button>
                </Link>
                <button
                  className="hero-cta secondary"
                  onClick={() => navigate("/loans-menu")}
                >
                  Explore Loans
                </button>
              </div>
            </div>
          </div>
          
          <div className="hero-stats landing-reveal delay-3">
            <div className="stat-item">
              <span className="stat-number">50K+</span>
              <span className="stat-label-home">Happy Customers</span>
            </div>
            <div className="stat-divider"></div>
            <div className="stat-item">
              <span className="stat-number">$500M+</span>
              <span className="stat-label-home">Loans Disbursed</span>
            </div>
            <div className="stat-divider"></div>
            <div className="stat-item">
              <span className="stat-number">24/7</span>
              <span className="stat-label-home">Support Available</span>
            </div>
          </div>
        </section> 
        
        <section className="feature-section landing-reveal delay-2">
          <FeatureContainer
            title="Hands-on banking"
            description={
              <>
                Enables users to perform essential financial activities 
                such as payments, fund transfers, loan management, 
                and account monitoring directly from their smartphones. 
                It offers a secure, convenient, 
                and real-time banking experience without 
                the need to visit a physical branch.
              </>
            }
            imgSrc="images/icon1.png"
            imgAlt="icon"
          />
          <FeatureContainerLeft
            title="Online LMS"
            description={
              <>
                Streamlines the entire loan lifecycle, 
                from application and approval to disbursement and repayment,
                through a single digital platform. It improves operational efficiency, 
                transparency, and customer experience  
                by enabling real-time tracking, automated workflows, 
                and secure data management.
              </>
            }
            imgSrc="images/icon-lms.png"
            imgAlt="icon"
          />
          <FeatureContainer
            title="End-to-end digital"
            description={
              <>
                Enables users to perform essential financial activities 
                such as payments, fund transfers, loan management, 
                and account monitoring directly from their smartphones. 
                It offers a secure, convenient, 
                and real-time banking experience without 
                the need to visit a physical branch.
              </>
            }
            imgSrc="images/icon1.png"
            imgAlt="icon"
          />
        </section>

        <section className="faq-section landing-reveal delay-2">
          <div className="faq-container">
            <div className="faq-header landing-reveal delay-3">
              <h2 className="faq-title">Frequently Asked Questions</h2>
              <p className="faq-subtitle">Find answers to common questions about our loan services</p>
            </div>

            <div className="faq-list">
              {faqs.map((faq) => (
                <div 
                  key={faq.id} 
                  className={`faq-item landing-reveal delay-${(faq.id % 4) + 1} ${openFaq === faq.id ? 'active' : ''}`}
                  onClick={() => toggleFaq(faq.id)}
                >
                  <div className="faq-question">
                    <h3>{faq.question}</h3>
                    <button className="faq-toggle" aria-label="Toggle answer">
                      {openFaq === faq.id ? <ChevronDown size={24} /> : <ChevronDown size={24} />}
                    </button>
                  </div>
                  <div className="faq-answer">
                    <p>{faq.answer}</p>
                  </div>
                </div>
              ))}
            </div>
          </div>
        </section>

        <section className="feedback-section landing-reveal delay-2">
          <div className="feedback-container landing-reveal delay-3">
            <h2 className="feedback-title">We'd Love to Hear From You</h2>
            <p className="feedback-subtitle">Share your thoughts and help us improve</p>
            <form className="feedback-form">
              <input type="email" placeholder="Enter your email" required />
              <textarea placeholder="Enter your feedback" required></textarea>
              <button type="submit">
                <Send size={18} />
                Send Feedback
              </button>
            </form>
          </div>
        </section>
      </div>
      
      <section className="footer-section landing-reveal delay-2">
        <div className="footer-content landing-reveal delay-3">
          <div className="footer-brand">
            <h3>LoanPro</h3>
            <p>Making loans simple and accessible for everyone</p>
          </div>
          <div className="footer-links">
            <div className="footer-column">
              <h4>Products</h4>
              <Link to="/loans-menu">Personal Loans</Link>
              <Link to="/loans-menu">Home Loans</Link>
              <Link to="/loans-menu">Business Loans</Link>
            </div>
            <div className="footer-column">
              <h4>Company</h4>
              <Link to="/">About Us</Link>
              <Link to="/register">Careers</Link>
              <Link to="/">Contact</Link>
            </div>
            <div className="footer-column">
              <h4>Legal</h4>
              <Link to="/">Privacy Policy</Link>
              <Link to="/">Terms of Service</Link>
              <Link to="/">Compliance</Link>
            </div>
          </div>
          <div className="footer-social">
            <h4>Follow Us</h4>
            <ul className="social-links">
              <li><Instagram size={20} /></li>
              <li><Mail size={20} /></li>
              <li><Youtube size={20} /></li>
            </ul>
          </div>
        </div>
        <div className="footer-bottom landing-reveal delay-4">
          <p>&copy; 2026 LoanPro. All rights reserved.</p>
        </div>
      </section>
    </>
  );
};

export default LandingPage;
