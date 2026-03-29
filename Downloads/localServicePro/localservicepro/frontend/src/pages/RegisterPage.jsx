import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

export default function RegisterPage() {
  const { register } = useAuth();
  const navigate = useNavigate();

  const [form, setForm] = useState({ name: '', email: '', password: '', role: 'USER' });
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [loading, setLoading] = useState(false);

  const handleChange = (e) => {
    setForm((prev) => ({ ...prev, [e.target.name]: e.target.value }));
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setSuccess('');
    setLoading(true);
    try {
      await register(form);
      setSuccess('Account created! Redirecting to login…');
      setTimeout(() => navigate('/login'), 800);
    } catch (err) {
      setError(err.response?.data?.message || 'Registration failed');
    } finally {
      setLoading(false);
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
          <h1>Create Your Account</h1>
          <p>Join as a customer or service provider and get started in under a minute.</p>
          <ul className="auth-features">
            <li><span className="auth-feat-dot" />Free to join, no hidden fees</li>
            <li><span className="auth-feat-dot" />Role-based access from day one</li>
            <li><span className="auth-feat-dot" />Start booking or listing immediately</li>
            <li><span className="auth-feat-dot" />Secure & private by design</li>
          </ul>
        </aside>

        <section className="auth-main">
          <h2>Create account</h2>
          <p className="auth-subtitle">Set up your profile in less than a minute</p>

          <form onSubmit={handleSubmit} className="form">
            <div className="field">
              <label>Full name</label>
              <input name="name" value={form.name} onChange={handleChange} placeholder="John Doe" required />
            </div>
            <div className="field">
              <label>Email address</label>
              <input name="email" type="email" value={form.email} onChange={handleChange} placeholder="you@example.com" required />
            </div>
            <div className="field">
              <label>Password</label>
              <div className="password-field">
                <input
                  name="password"
                  type={showPassword ? 'text' : 'password'}
                  value={form.password}
                  onChange={handleChange}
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
            <div className="field">
              <label>I am a</label>
              <select name="role" value={form.role} onChange={handleChange}>
                <option value="USER">Customer — looking for services</option>
                <option value="PROVIDER">Provider — offering services</option>
              </select>
            </div>

            {error && <p className="error">⚠ {error}</p>}
            {success && <p className="success">✓ {success}</p>}

            <button type="submit" disabled={loading} style={{ marginTop: 4 }}>
              {loading ? 'Creating account…' : 'Create account →'}
            </button>
          </form>

          <p className="auth-switch">
            Already have an account? <Link to="/login">Sign in</Link>
          </p>
        </section>
      </div>
    </div>
  );
}
