import { useState } from "react";
import { HeadphonesIcon, MessageCircle, HelpCircle, ChevronDown, ChevronUp, Send, Phone, Mail, Clock, CheckCircle } from "lucide-react";
import "../styles/userSupportSection.css";

const UserSupportSection = ({ customerId }) => {
  const [openFaq, setOpenFaq] = useState(null);
  const [ticket, setTicket] = useState({ subject: "", message: "", category: "" });
  const [submitting, setSubmitting] = useState(false);
  const [submitted, setSubmitted] = useState(false);

  const faqs = [
    { q: "How do I check my loan application status?", a: "Go to 'My Loans' tab in your dashboard. You'll see all your loan applications with their current status — Pending, Approved, or Rejected." },
    { q: "What documents are needed for KYC?", a: "You need any one of: Aadhaar Card, PAN Card, Passport, or Driving License. Ensure the document is valid and the photo is clear." },
    { q: "How is my EMI calculated?", a: "EMI = [P × R × (1+R)^N] / [(1+R)^N - 1], where P is the principal, R is monthly interest rate, and N is tenure in months." },
    { q: "When will my loan be disbursed?", a: "Once approved by admin, your loan is typically disbursed within 3–5 working days to your registered bank account." },
    { q: "Can I prepay or close my loan early?", a: "Yes! Contact our support team with your Loan ID to request a foreclosure. Prepayment charges may apply as per your loan agreement." },
    { q: "What happens if I miss an EMI?", a: "Late payment fees may be charged. Repeated missed EMIs can affect your credit score. Please contact support if you're facing financial difficulties." },
  ];

  // Mock tickets — replace with API
  const myTickets = [
    { id: "TKT-001", subject: "EMI not reflecting", status: "OPEN", date: "3 days ago" },
    { id: "TKT-002", subject: "KYC document re-upload", status: "RESOLVED", date: "2 weeks ago" },
  ];

  const handleSubmit = (e) => {
    e.preventDefault();
    if (!ticket.subject || !ticket.message) return;
    setSubmitting(true);
    // Replace with actual API call
    setTimeout(() => {
      setSubmitting(false);
      setSubmitted(true);
      setTicket({ subject: "", message: "", category: "" });
      setTimeout(() => setSubmitted(false), 4000);
    }, 1200);
  };

  return (
    <div className="uss2-root">
      {/* Contact Info */}
      <div className="uss2-contact-banner">
        <div className="uss2-contact-item">
          <Phone size={18} />
          <div>
            <p className="uss2-contact-label">Phone Support</p>
            <p className="uss2-contact-value">1800-123-4567</p>
          </div>
        </div>
        <div className="uss2-contact-divider"></div>
        <div className="uss2-contact-item">
          <Mail size={18} />
          <div>
            <p className="uss2-contact-label">Email Support</p>
            <p className="uss2-contact-value">support@lms.com</p>
          </div>
        </div>
        <div className="uss2-contact-divider"></div>
        <div className="uss2-contact-item">
          <Clock size={18} />
          <div>
            <p className="uss2-contact-label">Working Hours</p>
            <p className="uss2-contact-value">Mon–Sat, 9 AM – 6 PM</p>
          </div>
        </div>
      </div>

      <div className="uss2-grid">
        {/* Raise Ticket */}
        <div className="uss2-card">
          <div className="uss2-card-header">
            <MessageCircle size={16} />
            <h3>Raise a Support Ticket</h3>
          </div>
          {submitted ? (
            <div className="uss2-submitted">
              <CheckCircle size={36} />
              <p>Ticket submitted successfully!</p>
              <small>Our team will respond within 24 hours.</small>
            </div>
          ) : (
            <form className="uss2-ticket-form" onSubmit={handleSubmit}>
              <div className="uss2-field">
                <label>Category</label>
                <select value={ticket.category} onChange={(e) => setTicket({ ...ticket, category: e.target.value })}>
                  <option value="">Select a category</option>
                  <option value="LOAN">Loan Related</option>
                  <option value="EMI">EMI / Payment</option>
                  <option value="KYC">KYC Issue</option>
                  <option value="ACCOUNT">Account Issue</option>
                  <option value="OTHER">Other</option>
                </select>
              </div>
              <div className="uss2-field">
                <label>Subject</label>
                <input
                  type="text"
                  placeholder="Brief description of your issue"
                  value={ticket.subject}
                  onChange={(e) => setTicket({ ...ticket, subject: e.target.value })}
                  required
                />
              </div>
              <div className="uss2-field">
                <label>Message</label>
                <textarea
                  placeholder="Describe your issue in detail..."
                  rows={5}
                  value={ticket.message}
                  onChange={(e) => setTicket({ ...ticket, message: e.target.value })}
                  required
                />
              </div>
              <button className="uss2-submit-btn" type="submit" disabled={submitting}>
                <Send size={15} />
                {submitting ? "Submitting..." : "Submit Ticket"}
              </button>
            </form>
          )}
        </div>

        {/* Right Column: My Tickets + FAQ */}
        <div className="uss2-right-col">
          {/* My Tickets */}
          <div className="uss2-card">
            <div className="uss2-card-header">
              <HeadphonesIcon size={16} />
              <h3>My Tickets</h3>
            </div>
            {myTickets.length === 0 ? (
              <p className="uss2-empty">No tickets raised yet.</p>
            ) : (
              <div className="uss2-ticket-list">
                {myTickets.map((t) => (
                  <div key={t.id} className="uss2-ticket-row">
                    <div>
                      <p className="uss2-ticket-id">{t.id}</p>
                      <p className="uss2-ticket-subject">{t.subject}</p>
                    </div>
                    <div className="uss2-ticket-meta">
                      <span className={`uss2-ticket-status ${t.status === "OPEN" ? "uss2-open" : "uss2-resolved"}`}>
                        {t.status}
                      </span>
                      <p className="uss2-ticket-date">{t.date}</p>
                    </div>
                  </div>
                ))}
              </div>
            )}
          </div>

          {/* FAQ */}
          <div className="uss2-card">
            <div className="uss2-card-header">
              <HelpCircle size={16} />
              <h3>Frequently Asked Questions</h3>
            </div>
            <div className="uss2-faq-list">
              {faqs.map((faq, i) => (
                <div key={i} className="uss2-faq-item">
                  <button className="uss2-faq-question" onClick={() => setOpenFaq(openFaq === i ? null : i)}>
                    <span>{faq.q}</span>
                    {openFaq === i ? <ChevronUp size={16} /> : <ChevronDown size={16} />}
                  </button>
                  {openFaq === i && <div className="uss2-faq-answer">{faq.a}</div>}
                </div>
              ))}
            </div>
          </div>
        </div>
      </div>
    </div>
  );
};

export default UserSupportSection;