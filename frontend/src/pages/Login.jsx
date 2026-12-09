import { useState } from "react";
import { Link } from "react-router-dom";
import { Eye, EyeOff, Lock, Mail, Phone, User, ShieldCheck } from "lucide-react";
import FoodieBrand from "../components/FoodieBrand.jsx";
import { useAuth } from "../context.jsx";
import { api } from "../api.js";

export default function Login() {
  const { login, signup } = useAuth();

  const [mode, setMode] = useState("login");
  const [showPassword, setShowPassword] = useState(false);
  const [form, setForm] = useState({
    name: "",
    email: "",
    phone: "",
    password: "",
  });

  const [requestId, setRequestId] = useState("");
  const [requested, setRequested] = useState(false);
  const [otp, setOtp] = useState("");
  const [newPassword, setNewPassword] = useState("");
  const [confirmPassword, setConfirmPassword] = useState("");

  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const [busy, setBusy] = useState(false);

  const set = (key) => (event) =>
    setForm((current) => ({ ...current, [key]: event.target.value }));

  const clearMessages = () => {
    setError("");
    setNotice("");
  };

  const submit = async (event) => {
    event.preventDefault();
    clearMessages();
    setBusy(true);

    try {
      if (mode === "login") {
        await login(form.email, form.password);
      } else if (mode === "signup") {
        await signup(form);
      } else if (!requested) {
        const response = await api.post(
          "/customer/auth/password-reset/request",
          { email: form.email }
        );

        setRequestId(response.requestId);
        setNotice(response.message);
        setRequested(true);
      } else {
        if (newPassword !== confirmPassword) {
          setError("Passwords do not match.");
          return;
        }

        await api.post("/customer/auth/password-reset/confirm", {
          requestId,
          otp,
          newPassword,
        });

        setMode("login");
        setRequested(false);
        setRequestId("");
        setOtp("");
        setNewPassword("");
        setConfirmPassword("");
        setForm((current) => ({ ...current, password: "" }));
        setNotice("Password changed successfully. Please sign in with your new password.");
      }
    } catch (err) {
      setError(err.message || "Something went wrong. Please try again.");
    } finally {
      setBusy(false);
    }
  };

  const requestAnotherOtp = async () => {
    clearMessages();
    setBusy(true);

    try {
      const response = await api.post(
        "/customer/auth/password-reset/request",
        { email: form.email }
      );

      setRequestId(response.requestId);
      setNotice(response.message);
    } catch (err) {
      setError(err.message || "Could not request another OTP.");
    } finally {
      setBusy(false);
    }
  };

  const backToLogin = () => {
    setMode("login");
    setRequested(false);
    setRequestId("");
    setOtp("");
    setNewPassword("");
    setConfirmPassword("");
    clearMessages();
  };

  return (
    <div className="auth-page auth-page-login">
      <div className="auth-side">
        <FoodieBrand className="auth-brand" subtitle="Food Delivery" />
        <span className="auth-side-kicker">FOODIE · CUSTOMER</span>
        <h1>Hungry?<br />We&apos;ve got you.</h1>
        <p>Order fresh from nearby restaurants</p>
        <span className="auth-side-note">
          Explore curated menus, apply instant offers, and track your order live from kitchen to doorstep.
        </span>
      </div>

      <div className="auth-main">
        <form className="auth-card" onSubmit={submit}>
          <div className="auth-card-eyebrow">
            <span />
            {mode === "login"
              ? "SECURE SIGN IN"
              : mode === "signup"
                ? "CREATE ACCOUNT"
                : "ACCOUNT RECOVERY"}
          </div>

          <h2>
            {mode === "login"
              ? "Customer login"
              : mode === "signup"
                ? "Create account"
                : requested
                  ? "Verify OTP"
                  : "Forgot password?"}
          </h2>

          {mode !== "forgot" ? (
            <p className="muted">
              {mode === "login" ? "Sign in to order food, or " : "Already have an account? "}
              <button
                type="button"
                className="password-reset-link"
                onClick={() => {
                  setMode(mode === "login" ? "signup" : "login");
                  clearMessages();
                }}
              >
                {mode === "login" ? "create a new account" : "sign in here"}
              </button>
            </p>
          ) : (
            <p className="muted">
              {requested
                ? "Enter the six-digit OTP sent to your registered email address and choose a new password."
                : "Enter your registered email address. We will send a recovery OTP to this email address."}
            </p>
          )}

          {mode === "signup" && (
            <>
              <label className="field">
                <span className="field-label">Full name</span>
                <span className="input-icon">
                  <User size={16} />
                  <input
                    placeholder="Full name"
                    value={form.name}
                    onChange={set("name")}
                    required
                  />
                </span>
              </label>

              <label className="field">
                <span className="field-label">Phone number</span>
                <span className="input-icon">
                  <Phone size={16} />
                  <input
                    placeholder="Phone number"
                    inputMode="tel"
                    value={form.phone}
                    onChange={set("phone")}
                    required
                  />
                </span>
              </label>
            </>
          )}

          <label className="field">
            <span className="field-label">Email address</span>
            <span className="input-icon">
              <Mail size={16} />
              <input
                type="email"
                placeholder="you@example.com"
                autoComplete="email"
                value={form.email}
                onChange={set("email")}
                disabled={mode === "forgot" && requested}
                required
              />
            </span>
          </label>

          {mode === "login" && (
            <>
              <label className="field">
                <span className="field-label">Password</span>
                <span className="input-icon">
                  <Lock size={16} />
                  <input
                    type={showPassword ? "text" : "password"}
                    placeholder="Password"
                    autoComplete="current-password"
                    value={form.password}
                    onChange={set("password")}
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

              <button
                type="button"
                className="password-reset-link"
                onClick={() => {
                  setMode("forgot");
                  setRequested(false);
                  clearMessages();
                }}
              >
                Forgot password?
              </button>
            </>
          )}

          {mode === "signup" && (
            <label className="field">
              <span className="field-label">Password</span>
              <span className="input-icon">
                <Lock size={16} />
                <input
                  type={showPassword ? "text" : "password"}
                  placeholder="Create a password"
                  minLength={6}
                  autoComplete="new-password"
                  value={form.password}
                  onChange={set("password")}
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
          )}

          {mode === "forgot" && requested && (
            <>
              <label className="field">
                <span className="field-label">One-time password (OTP)</span>
                <span className="input-icon">
                  <ShieldCheck size={16} />
                  <input
                    inputMode="numeric"
                    autoComplete="one-time-code"
                    placeholder="Enter OTP"
                    maxLength={6}
                    value={otp}
                    onChange={(event) => setOtp(event.target.value.replace(/\D/g, ""))}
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
                    autoComplete="new-password"
                    placeholder="At least 6 characters"
                    minLength={6}
                    maxLength={100}
                    value={newPassword}
                    onChange={(event) => setNewPassword(event.target.value)}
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
                    autoComplete="new-password"
                    placeholder="Re-enter new password"
                    minLength={6}
                    maxLength={100}
                    value={confirmPassword}
                    onChange={(event) => setConfirmPassword(event.target.value)}
                    required
                  />
                </span>
              </label>
            </>
          )}

          {notice && <div className="password-reset-note" role="status">{notice}</div>}
          {error && <div className="form-error" role="alert">{error}</div>}

          <button className="btn btn-danger btn-block" disabled={busy}>
            {busy
              ? "Please wait..."
              : mode === "login"
                ? "Log in"
                : mode === "signup"
                  ? "Create account"
                  : requested
                    ? "Reset password"
                    : "Send OTP"}
          </button>

          {mode === "forgot" && requested && (
            <button
              type="button"
              className="password-reset-link"
              disabled={busy}
              onClick={requestAnotherOtp}
            >
              Resend OTP
            </button>
          )}

          {mode === "forgot" && (
            <button
              type="button"
              className="password-reset-link"
              onClick={backToLogin}
              disabled={busy}
            >
              Back to login
            </button>
          )}

          {mode !== "forgot" && (
            <>
              <p className="small muted">
                By continuing, you agree to Foodie&apos;s Terms &amp; Conditions and Privacy Policy.
              </p>

              <div className="admin-portal-links">
                <span>Partner or Admin? Switch portal</span>
                <Link to="/seller/login">Seller</Link>
                <Link to="/rider">Rider</Link>
                <Link to="/admin/login">Admin</Link>
              </div>
            </>
          )}
        </form>
      </div>
    </div>
  );
}
