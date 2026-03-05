import { useState, useEffect, useRef } from "react";
import "../styles/virtualAssistant.css";
import { BotMessageSquare, X, Send } from "lucide-react";

const VirtualAssistant = () => {
  const [open, setOpen] = useState(false);
  const [messages, setMessages] = useState([]);
  const [inputValue, setInputValue] = useState("");
  const [suggestedQuestions, setSuggestedQuestions] = useState([]);
  const messagesEndRef = useRef(null);

  const faqData = {
    initial: [
      "How do I apply for a loan?",
      "What documents are required?",
      "How long does approval take?",
      "What are the interest rates?"
    ],
    "How do I apply for a loan?": {
      answer: "To apply for a loan, follow these steps:\n\n1. Create a customer account\n2. Navigate to 'Apply' in the menu\n3. Complete KYC verification\n4. Wait for KYC approval\n5. Fill out loan application\n6. Submit and track your status\n\nWould you like to know more about any specific step?",
      suggestions: [
        "Tell me about KYC verification",
        "What documents are required?",
        "How do I track my application?"
      ]
    },
    "What documents are required?": {
      answer: "For a loan application, you'll need:\n\n• Government-issued ID (Passport/Driver's License)\n• Proof of income (3 months salary slips)\n• Bank statements (6 months)\n• Address proof (Utility bill/Rental agreement)\n• Employment verification letter\n• Recent photographs\n\nAdditional documents may be required based on loan type.",
      suggestions: [
        "What are the eligibility criteria?",
        "How long does approval take?",
        "Can I upload documents online?"
      ]
    },
    "How long does approval take?": {
      answer: "Our loan approval process typically takes:\n\n• KYC Verification: 24-48 hours\n• Loan Application Review: 2-3 business days\n• Final Approval: 1-2 business days\n\nTotal time: 4-7 business days on average. You'll receive updates via SMS and email at each stage!",
      suggestions: [
        "How can I speed up the process?",
        "What are the interest rates?",
        "How do I track my application?"
      ]
    },
    "What are the interest rates?": {
      answer: "Our competitive interest rates vary by loan type:\n\n• Personal Loan: Starting from 8.5%\n• Home Loan: Starting from 6.5%\n• Auto Loan: Starting from 7.2%\n• Education Loan: Starting from 6.0%\n• Business Loan: Starting from 9.0%\n\nRates depend on credit score, income, and loan amount.",
      suggestions: [
        "How is my interest rate calculated?",
        "Can I prepay my loan?",
        "What types of loans do you offer?"
      ]
    },
    "Tell me about KYC verification": {
      answer: "KYC (Know Your Customer) is a mandatory verification process:\n\n• Upload identity and address proof\n• Our team verifies documents\n• Typically completed in 24-48 hours\n• You'll receive email notification once approved\n• Required before loan application\n\nThis ensures secure and compliant lending!",
      suggestions: [
        "What documents are required?",
        "How long does approval take?",
        "Can I resubmit KYC documents?"
      ]
    },
    "How do I track my application?": {
      answer: "Tracking your application is easy!\n\n• Log in to your account\n• Go to 'My Applications' section\n• View real-time status updates\n• Check pending requirements\n• Download approval letters\n\nYou'll also receive SMS and email notifications!",
      suggestions: [
        "How do I apply for a loan?",
        "What happens after approval?",
        "Can I cancel my application?"
      ]
    },
    "What are the eligibility criteria?": {
      answer: "General eligibility requirements:\n\n• Age: 21-65 years\n• Minimum income: Varies by loan type\n• Employment: Salaried or Self-employed\n• Credit Score: 650+ preferred\n• Residence: Valid address proof\n• No major loan defaults\n\nSpecific criteria may vary by loan product.",
      suggestions: [
        "What if my credit score is low?",
        "What types of loans do you offer?",
        "How do I apply for a loan?"
      ]
    },
    "Can I prepay my loan?": {
      answer: "Yes! We offer flexible prepayment options:\n\n• Partial prepayment allowed\n• Full settlement anytime\n• Minimal or no prepayment charges\n• Saves interest costs\n• Process online or at branch\n\nCheck your loan agreement for specific terms!",
      suggestions: [
        "What are the interest rates?",
        "How do I make a prepayment?",
        "What types of loans do you offer?"
      ]
    }
  };

  const scrollToBottom = () => {
    messagesEndRef.current?.scrollIntoView({ behavior: "smooth" });
  };

  useEffect(() => {
    scrollToBottom();
  }, [messages]);

  useEffect(() => {
    if (open && messages.length === 0) {
      const welcomeMessage = {
        type: "bot",
        text: "👋 Hi! I'm your Loan Assistant. How can I help you today?",
        timestamp: new Date()
      };
      setMessages([welcomeMessage]);
      setSuggestedQuestions(faqData.initial);
    }
  }, [open]);

  const handleQuestionClick = (question) => {
    const userMessage = {
      type: "user",
      text: question,
      timestamp: new Date()
    };
    setMessages(prev => [...prev, userMessage]);
    setSuggestedQuestions([]);

    setTimeout(() => {
      const response = faqData[question];
      if (response) {
        const botMessage = {
          type: "bot",
          text: response.answer,
          timestamp: new Date()
        };
        setMessages(prev => [...prev, botMessage]);
        setSuggestedQuestions(response.suggestions || faqData.initial);
      }
    }, 800);
  };

  const handleSendMessage = (e) => {
    e.preventDefault();
    if (!inputValue.trim()) return;

    const userMessage = {
      type: "user",
      text: inputValue,
      timestamp: new Date()
    };
    setMessages(prev => [...prev, userMessage]);
    setInputValue("");
    setSuggestedQuestions([]);

    setTimeout(() => {
      const botMessage = {
        type: "bot",
        text: "I'm currently set up to answer specific questions. Please select from the suggested questions below, or contact our support team for personalized assistance!",
        timestamp: new Date()
      };
      setMessages(prev => [...prev, botMessage]);
      setSuggestedQuestions(faqData.initial);
    }, 800);
  };

  return (
    <>
      <button
        className="chatbot-button"
        onClick={() => setOpen(!open)}
        aria-label="Open chat assistant"
      >
        <BotMessageSquare size={28} />
        {!open && <span className="chat-badge">?</span>}
      </button>

      {open && (
        <div className="chatbot-window">
          <div className="chatbot-header">
            <div className="header-info">
              <div className="bot-avatar">
                <BotMessageSquare size={24} />
              </div>
              <div className="header-text">
                <span className="header-title">Loan Assistant</span>
                <span className="header-status">Online</span>
              </div>
            </div>
            <button 
              className="close-button" 
              onClick={() => setOpen(false)}
              aria-label="Close chat"
            >
              <X size={20} />
            </button>
          </div>

          <div className="chatbot-body">
            {messages.map((message, index) => (
              <div
                key={index}
                className={`message ${message.type === "user" ? "user-message" : "bot-message"}`}
              >
                {message.type === "bot" && (
                  <div className="message-avatar">
                    <BotMessageSquare size={20} />
                  </div>
                )}
                <div className="message-content">
                  <div className="message-bubble">
                    {message.text.split('\n').map((line, i) => (
                      <span key={i}>
                        {line}
                        {i < message.text.split('\n').length - 1 && <br />}
                      </span>
                    ))}
                  </div>
                  <span className="message-time">
                    {message.timestamp.toLocaleTimeString([], { 
                      hour: '2-digit', 
                      minute: '2-digit' 
                    })}
                  </span>
                </div>
              </div>
            ))}

            {suggestedQuestions.length > 0 && (
              <div className="suggested-questions">
                <p className="suggestions-label">Suggested questions:</p>
                {suggestedQuestions.map((question, index) => (
                  <button
                    key={index}
                    className="suggestion-chip"
                    onClick={() => handleQuestionClick(question)}
                  >
                    {question}
                  </button>
                ))}
              </div>
            )}

            <div ref={messagesEndRef} />
          </div>

          <div className="chatbot-footer">
            <form onSubmit={handleSendMessage} className="input-form">
              <input
                type="text"
                placeholder="Type your message..."
                value={inputValue}
                onChange={(e) => setInputValue(e.target.value)}
                className="message-input"
              />
              <button 
                type="submit" 
                className="send-button"
                aria-label="Send message"
              >
                <Send size={20} />
              </button>
            </form>
          </div>
        </div>
      )}
    </>
  );
};

export default VirtualAssistant;