
import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { Eye, EyeOff, Lock, Mail, KeyRound } from "lucide-react";
import FoodieBrand from "../../components/FoodieBrand.jsx";
import { sellerApi } from "../api";
import { useToast } from "../../context.jsx";
import "../seller.css";

export default function SellerLogin() {
  const navigate = useNavigate();
  const toast = useToast();

  const [mode, setMode] = useState("login");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [otp, setOtp] = useState("");
  const [requestId, setRequestId] = useState("");
  const [newPassword, setNewPassword] = useState("");
  const [confirmPassword, setConfirmPassword] = useState("");
  const [showPassword, setShowPassword] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");

  async function handleLogin(event) {
    event.preventDefault();
    setError("");

    if (!email.trim() || !password) {
      setError("Please enter your email and password.");
      return;
    }

    setLoading(true);

    try {
      await sellerApi.login(email.trim(), password);
      toast("Seller login successful", "success");
      navigate("/seller", { replace: true });
    } catch (err) {
      const message = err.message || "Login failed. Please try again.";
      setError(message);
      toast(message, "error");
    } finally {
      setLoading(false);
    }
  }

  async function handleRequestOtp(event) {
    event.preventDefault();
    setError("");

    if (!email.trim()) {
      setError("Please enter your registered email address.");
      return;
    }

    setLoading(true);

    try {
      const result = await sellerApi.requestPasswordReset(email.trim());
      setRequestId(result.requestId);
      setMode("confirm");
      toast("If the account is eligible, an OTP has been sent to its email.", "success");
    } catch (err) {
      setError(err.message || "Unable to process the request. Please try again.");
    } finally {
      setLoading(false);
    }
  }

  async function handleResetPassword(event) {
    event.preventDefault();
    setError("");

    if (!otp.trim() || !newPassword || !confirmPassword) {
      setError("Please complete all fields.");
      return;
    }

    if (!/^\d{6}$/.test(otp.trim())) {
      setError("Enter the six-digit OTP.");
      return;
    }

    if (newPassword.length < 8) {
      setError("Your new password must contain at least 8 characters.");
      return;
    }

    if (newPassword !== confirmPassword) {
      setError("The passwords do not match.");
      return;
    }

    setLoading(true);

    try {
      await sellerApi.confirmPasswordReset(
        requestId,
        email.trim(),
        otp.trim(),
        newPassword
      );

      toast("Password reset successful. Please log in.", "success");
      setPassword("");
      setOtp("");
      setNewPassword("");
      setConfirmPassword("");
      setRequestId("");
      setMode("login");
    } catch (err) {
      setError(err.message || "Password reset failed. Please try again.");
    } finally {
      setLoading(false);
    }
  }

  function backToLogin() {
    setMode("login");
    setError("");
    setOtp("");
    setNewPassword("");
    setConfirmPassword("");
    setRequestId("");
  }

  return (
    <div className="auth-page auth-page-login">
      <div className="auth-side">
        <FoodieBrand className="auth-brand" subtitle="Restaurant Partner" />
        <span className="auth-side-kicker">FOODIE · SELLER</span>
        <h1>Grow your<br />kitchen.</h1>
        <p>Seller console</p>
        <span className="auth-side-note">
          Accept live customer orders, update your menu availability, and track restaurant earnings in one place.
        </span>
      </div>

      <div className="auth-main">
        {mode === "login" && (
          <form className="auth-card" onSubmit={handleLogin}>
            <div className="auth-card-eyebrow"><span /> SECURE SIGN IN</div>
            <h2>Seller login</h2>
            <p className="muted">Sign in to manage your restaurant on Foodie.</p>

            <label className="field">
              <span className="field-label">Email address</span>
              <span className="input-icon">
                <Mail size={16} />
                <input
                  id="seller-email"
                  type="email"
                  value={email}
                  onChange={(event) => setEmail(event.target.value)}
                  placeholder="Enter your registered email"
                  autoComplete="username"
                  autoFocus
                  required
                />
              </span>
            </label>

            <label className="field">
              <span className="field-label">Password</span>
              <span className="input-icon">
                <Lock size={16} />
                <input
                  id="seller-password"
                  type={showPassword ? "text" : "password"}
                  value={password}
                  onChange={(event) => setPassword(event.target.value)}
                  placeholder="Enter your password"
                  autoComplete="current-password"
                  required
                />
                <button
                  type="button"
                  className="eye"
                  onClick={() => setShowPassword((value) => !value)}
                  aria-label={showPassword ? "Hide password" : "Show password"}
                >
                  {showPassword ? <EyeOff size={16} /> : <Eye size={16} />}
                </button>
              </span>
            </label>

            {error && <div className="form-error" role="alert">{error}</div>}

            <button
              type="submit"
              className="btn btn-danger btn-block"
              disabled={loading || !email.trim() || !password}
            >
              {loading ? "Signing in..." : "Log in"}
            </button>

            <div className="portal-auth-links">
              <button
                type="button"
                className="password-reset-link"
                onClick={() => {
                  setError("");
                  setMode("request");
                }}
              >
                Forgot password?
              </button>
              <Link to="/seller/register" className="password-reset-link">
                New restaurant? Create seller account
              </Link>
            </div>

            <div className="admin-portal-links">
              <span>Switch portal</span>
              <Link to="/login">Customer</Link>
              <Link to="/rider">Rider</Link>
              <Link to="/admin/login">Admin</Link>
            </div>
          </form>
        )}

        {mode === "request" && (
          <form className="auth-card" onSubmit={handleRequestOtp}>
            <div className="auth-card-eyebrow"><span /> ACCOUNT RECOVERY</div>
            <h2>Forgot password?</h2>
            <p className="muted">
              Enter your registered seller email address. We will send an OTP if the account is eligible.
            </p>

            <label className="field">
              <span className="field-label">Registered email address</span>
              <span className="input-icon">
                <Mail size={16} />
                <input
                  type="email"
                  value={email}
                  onChange={(event) => setEmail(event.target.value)}
                  placeholder="Enter your registered email"
                  autoFocus
                  required
                />
              </span>
            </label>

            {error && <div className="form-error" role="alert">{error}</div>}

            <button
              type="submit"
              className="btn btn-danger btn-block"
              disabled={loading || !email.trim()}
            >
              {loading ? "Sending OTP..." : "Send OTP"}
            </button>

            <div className="portal-auth-links">
              <button type="button" className="password-reset-link" onClick={backToLogin}>
                Back to login
              </button>
            </div>
          </form>
        )}

        {mode === "confirm" && (
          <form className="auth-card" onSubmit={handleResetPassword}>
            <div className="auth-card-eyebrow"><span /> VERIFY & RESET</div>
            <h2>Reset password</h2>
            <p className="muted">
              Enter the six-digit OTP sent to your registered email and choose a new password.
            </p>

            <label className="field">
              <span className="field-label">Six-digit OTP</span>
              <span className="input-icon">
                <KeyRound size={16} />
                <input
                  type="text"
                  inputMode="numeric"
                  maxLength={6}
                  value={otp}
                  onChange={(event) => setOtp(event.target.value.replace(/\D/g, ""))}
                  placeholder="Enter OTP"
                  autoFocus
                  required
                />
              </span>
            </label>

            <label className="field">
              <span className="field-label">New password</span>
              <span className="input-icon">
                <Lock size={16} />
                <input
                  type="password"
                  value={newPassword}
                  onChange={(event) => setNewPassword(event.target.value)}
                  placeholder="At least 8 characters"
                  autoComplete="new-password"
                  required
                />
              </span>
            </label>

            <label className="field">
              <span className="field-label">Confirm new password</span>
              <span className="input-icon">
                <Lock size={16} />
                <input
                  type="password"
                  value={confirmPassword}
                  onChange={(event) => setConfirmPassword(event.target.value)}
                  placeholder="Re-enter new password"
                  autoComplete="new-password"
                  required
                />
              </span>
            </label>

            {error && <div className="form-error" role="alert">{error}</div>}

            <button
              type="submit"
              className="btn btn-danger btn-block"
              disabled={loading}
            >
              {loading ? "Resetting password..." : "Reset password"}
            </button>

            <div className="portal-auth-links">
              <button type="button" className="password-reset-link" onClick={backToLogin}>
                Back to login
              </button>
            </div>
          </form>
        )}
      </div>
    </div>
  );
}
