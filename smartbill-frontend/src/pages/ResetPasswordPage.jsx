
import { useEffect, useRef, useState } from "react";
import { Link, useSearchParams, useNavigate } from "react-router-dom";
import { LockKeyhole, ArrowLeft } from "lucide-react";
import passwordResetService from "../services/passwordResetService";
import "../styles/password-reset.css";

const ResetPasswordPage = () => {
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();

  const token = searchParams.get("token") || "";

  const [newPassword, setNewPassword] = useState("");
  const [confirmPassword, setConfirmPassword] = useState("");
  const [loading, setLoading] = useState(false);
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");

  const redirectTimerRef = useRef(null);

  useEffect(() => {
    return () => {
      if (redirectTimerRef.current) {
        clearTimeout(redirectTimerRef.current);
      }
    };
  }, []);

  const handleSubmit = async (e) => {
    e.preventDefault();

    setMessage("");
    setError("");

    if (!token) {
      setError("Reset token is missing. Please request a new reset link.");
      return;
    }

    if (newPassword.length < 8 || newPassword.length > 100) {
      setError("Password must contain 8 to 100 characters.");
      return;
    }

    if (newPassword !== confirmPassword) {
      setError("Passwords do not match.");
      return;
    }

    try {
      setLoading(true);

      const response = await passwordResetService.resetPassword(
        token,
        newPassword
      );

      setMessage(
        typeof response === "string"
          ? response
          : "Password reset successful. Please login again."
      );

      setNewPassword("");
      setConfirmPassword("");

      redirectTimerRef.current = setTimeout(() => {
        navigate("/login");
      }, 2000);
    } catch (err) {
      setError(
        err.response?.data?.message ||
          "Password reset failed. The link may have expired."
      );
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="password-page">
      <div className="password-card">
        <div className="password-icon">
          <LockKeyhole size={27} />
        </div>

        <h1>Reset Password</h1>

        <p className="password-description">
          Create a new password for your account.
        </p>

        <form onSubmit={handleSubmit}>
          <label>New Password</label>

          <input
            type="password"
            value={newPassword}
            onChange={(e) => setNewPassword(e.target.value)}
            placeholder="Enter new password"
            minLength={8}
            maxLength={100}
            autoComplete="new-password"
            required
          />

          <label>Confirm Password</label>

          <input
            type="password"
            value={confirmPassword}
            onChange={(e) => setConfirmPassword(e.target.value)}
            placeholder="Confirm new password"
            minLength={8}
            maxLength={100}
            autoComplete="new-password"
            required
          />

          {error && <div className="password-error">{error}</div>}

          {message && <div className="password-success">{message}</div>}

          <button type="submit" disabled={loading || !token}>
            {loading ? "Updating..." : "Reset Password"}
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

export default ResetPasswordPage;
