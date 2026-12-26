
import { useState } from "react";
import { Link } from "react-router-dom";
import { Mail, ArrowLeft, Send } from "lucide-react";
import passwordResetService from "../services/passwordResetService";
import "../styles/password-reset.css";

const ForgotPasswordPage = () => {
  const [email, setEmail] = useState("");
  const [loading, setLoading] = useState(false);
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");

  const handleSubmit = async (e) => {
    e.preventDefault();

    setMessage("");
    setError("");

    if (!email.trim()) {
      setError("Please enter your email address.");
      return;
    }

    try {
      setLoading(true);

      await passwordResetService.forgotPassword(email.trim());

       setMessage("If the account exists, a password reset email will be sent.");
    } catch (err) {
      setError(
        err.response?.data?.message ||
        "Unable to process your request. Please try again."
      );
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="password-page">
      <div className="password-card">
        <div className="password-icon">
          <Mail size={27} />
        </div>

        <h1>Forgot Password?</h1>
        <p className="password-description">
          Enter your registered email address. If your account exists,
          you will receive a password reset link.
        </p>

        <form onSubmit={handleSubmit}>
          <label>Email Address</label>

          <input
            type="email"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            placeholder="Enter your registered email"
            autoComplete="email"
            required
          />

          {error && <div className="password-error">{error}</div>}
          {message && <div className="password-success">{message}</div>}

          <button type="submit" disabled={loading}>
            {loading ? "Sending..." : "Send Reset Link"}
            {!loading && <Send size={17} />}
          </button>
        </form>

        <Link to="/login" className="password-back-link">
          <ArrowLeft size={16} />
          Back to Login
        </Link>
      </div>
    </div>
  );
};

export default ForgotPasswordPage;
