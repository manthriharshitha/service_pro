import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import axiosClient from '../api/axiosClient';
import { useAuth } from '../context/AuthContext';

export default function LoginPage() {
  const { login } = useAuth();
  const navigate = useNavigate();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);
  const [forgotOpen, setForgotOpen] = useState(false);
  const [forgotEmail, setForgotEmail] = useState('');
  const [forgotReason, setForgotReason] = useState('');
  const [forgotLoading, setForgotLoading] = useState(false);
  const [forgotMessage, setForgotMessage] = useState('');
  const [forgotError, setForgotError] = useState('');

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      const role = await login(email, password);
      if (role === 'USER') navigate('/dashboard');
      else if (role === 'PROVIDER') navigate('/provider-dashboard');
      else navigate('/admin-dashboard');
    } catch (err) {
      setError(err.response?.data?.message || 'Invalid credentials');
    } finally {
      setLoading(false);
    }
  };

  const handleRequestPasswordReset = async (e) => {
    e.preventDefault();
    setForgotError('');
    setForgotMessage('');

    const targetEmail = (forgotEmail || email).trim();
    if (!targetEmail) {
      setForgotError('Please enter your email address.');
      return;
    }

    setForgotLoading(true);
    try {
      const response = await axiosClient.post('/auth/password-reset-request', {
        email: targetEmail,
        reason: forgotReason,
      });
      setForgotMessage(response.data?.message || 'If the account exists, a reset request has been recorded.');
      setForgotReason('');
    } catch (err) {
      setForgotError(err.response?.data?.message || 'Unable to submit password reset request.');
    } finally {
      setForgotLoading(false);
    }
  };

  return (
    <div className="auth-shell">
      <div className="auth-card fade-in">
        <aside className="auth-side">
          <div className="auth-logo">
            <div className="auth-logo-icon">⚡</div>
            <span className="auth-logo-text">ServicePro</span>
          </div>
          <div className="auth-divider" />
          <h1>Your Local Services,<br />Managed Professionally</h1>
          <p>The all-in-one platform for booking, managing, and growing local service businesses.</p>
          <ul className="auth-features">
            <li><span className="auth-feat-dot" />Book verified local service providers</li>
            <li><span className="auth-feat-dot" />Real-time booking management</li>
            <li><span className="auth-feat-dot" />Secure payments & transparent pricing</li>
            <li><span className="auth-feat-dot" />Role-based dashboards for all users</li>
          </ul>
        </aside>

        <section className="auth-main">
          <h2>Welcome back</h2>
          <p className="auth-subtitle">Enter your credentials to access your dashboard</p>

          <form onSubmit={handleSubmit} className="form">
            <div className="field">
              <label>Email address</label>
              <input
                type="email"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="you@example.com"
                required
              />
            </div>
            <div className="field">
              <label>Password</label>
              <div className="password-field">
                <input
                  type={showPassword ? 'text' : 'password'}
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  placeholder="••••••••"
                  required
                />
                <button
                  type="button"
                  className="password-toggle"
                  onClick={() => setShowPassword((prev) => !prev)}
                >
                  {showPassword ? 'Hide' : 'Show'}
                </button>
              </div>
            </div>

            <div style={{ marginTop: -4, marginBottom: 8 }}>
              <button
                type="button"
                className="btn-link"
                onClick={() => {
                  setForgotOpen((prev) => !prev);
                  setForgotError('');
                  setForgotMessage('');
                  if (!forgotEmail && email) {
                    setForgotEmail(email);
                  }
                }}
              >
                {forgotOpen ? 'Close forgot password' : 'Forgot password?'}
              </button>
            </div>

            {forgotOpen && (
              <div className="section-card" style={{ marginBottom: 10 }}>
                <h3 style={{ marginTop: 0, marginBottom: 8 }}>Password Reset Request</h3>
                <p className="muted-text" style={{ marginBottom: 10 }}>
                  Submit your email. Admin will review and reset your password.
                </p>
                <div className="field">
                  <label>Email</label>
                  <input
                    type="email"
                    value={forgotEmail}
                    onChange={(event) => setForgotEmail(event.target.value)}
                    placeholder="you@example.com"
                    required
                  />
                </div>
                <div className="field">
                  <label>Reason (optional)</label>
                  <input
                    value={forgotReason}
                    onChange={(event) => setForgotReason(event.target.value)}
                    placeholder="I forgot my password"
                  />
                </div>
                {forgotMessage && <p className="success">{forgotMessage}</p>}
                {forgotError && <p className="error">⚠ {forgotError}</p>}
                <button type="button" onClick={handleRequestPasswordReset} disabled={forgotLoading}>
                  {forgotLoading ? 'Submitting...' : 'Submit Reset Request'}
                </button>
              </div>
            )}

            {error && <p className="error">⚠ {error}</p>}

            <button type="submit" disabled={loading} style={{ marginTop: 4 }}>
              {loading ? 'Signing in…' : 'Sign in →'}
            </button>
          </form>

          <p className="auth-switch">
            Don&apos;t have an account? <Link to="/register">Create one</Link>
          </p>
        </section>
      </div>
    </div>
  );
}
