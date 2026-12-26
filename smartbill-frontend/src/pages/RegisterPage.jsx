
import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import {
  Eye,
  EyeOff,
  Store,
  ArrowRight,
  ShieldCheck,
  UserRound,
  Mail,
  Building2,
  LockKeyhole,
} from 'lucide-react';
import { motion } from 'framer-motion';

import { useAuth } from '../context/AuthContext';
import '../styles/auth.css';

export default function RegisterPage() {
  const { register } = useAuth();
  const navigate = useNavigate();

  const [form, setForm] = useState({
    name: '',
    email: '',
    password: '',
    businessName: '',
  });

  const [showPassword, setShowPassword] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  const handleChange = (e) => {
    setForm({
      ...form,
      [e.target.name]: e.target.value,
    });
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');

    if (
      !form.name.trim() ||
      !form.email.trim() ||
      !form.password ||
      !form.businessName.trim()
    ) {
      setError('Please fill in all fields.');
      return;
    }

    if (form.password.length < 8) {
      setError('Password must contain at least 8 characters.');
      return;
    }

    try {
      setLoading(true);

      await register({
        name: form.name.trim(),
        email: form.email.trim(),
        password: form.password,
        businessName: form.businessName.trim(),
      });

      navigate('/select-business');
    } catch (err) {
      setError(
        err.response?.data?.message ||
        err.response?.data?.error ||
        `Registration failed (${err.response?.status || 'Network Error'}). Please try again.`
      );
    } finally {
      setLoading(false);
    }
  };

  return (
    <main className="sb-auth-page">
      <motion.div
        className="sb-auth-shell sb-register-shell"
        initial={{ opacity: 0, y: 22 }}
        animate={{ opacity: 1, y: 0 }}
        transition={{ duration: 0.45 }}
      >
        <section className="sb-auth-showcase">
          <div className="sb-showcase-top">
            <div className="sb-auth-brand">
              <div className="sb-auth-logo">
                <Store size={23} />
              </div>

              <div>
                <h3>SmartBill <span>360</span></h3>
                <p>BUSINESS MANAGEMENT</p>
              </div>
            </div>

            <span className="sb-platform-tag">GET STARTED</span>
          </div>

          <div className="sb-showcase-content">
            <span className="sb-showcase-eyebrow">
              <span className="sb-eyebrow-dot" />
              YOUR BUSINESS. YOUR CONTROL.
            </span>

            <h1>
              A smarter way
              <br />
              to <span>manage business.</span>
            </h1>

            <p className="sb-showcase-description">
              Bring your billing, inventory and business
              operations together in one organized workspace.
            </p>

            <div className="sb-feature-list">
              <div className="sb-feature-item">
                <div className="sb-feature-icon">
                  <Store size={19} />
                </div>
                <div>
                  <h4>One Business Workspace</h4>
                  <p>Organize your business operations in one place.</p>
                </div>
              </div>

              <div className="sb-feature-item">
                <div className="sb-feature-icon">
                  <Building2 size={19} />
                </div>
                <div>
                  <h4>Branch Management</h4>
                  <p>Build a connected business structure.</p>
                </div>
              </div>

              <div className="sb-feature-item">
                <div className="sb-feature-icon">
                  <ShieldCheck size={19} />
                </div>
                <div>
                  <h4>Controlled Access</h4>
                  <p>Manage your workspace with secure access.</p>
                </div>
              </div>
            </div>
          </div>

          <div className="sb-showcase-bottom">
            <span>SMARTBILL 360</span>
            <span>BUILT FOR BETTER BUSINESS</span>
          </div>
        </section>

        <section className="sb-auth-form-section sb-register-section">
          <div className="sb-auth-form-inner">
            <div className="sb-mobile-brand">
              <div className="sb-auth-logo">
                <Store size={22} />
              </div>
              <h3>SmartBill <span>360</span></h3>
            </div>

            <div className="sb-auth-heading">
              <span className="sb-auth-kicker">CREATE YOUR WORKSPACE</span>
              <h2>Get started.</h2>
              <p>
                Enter your details to create your business account.
              </p>
            </div>

            {error && (
              <div className="sb-auth-error" role="alert">
                {error}
              </div>
            )}

            <form onSubmit={handleSubmit}>
              <div className="sb-form-group">
                <label htmlFor="register-name">
                  <UserRound size={14} />
                  Full name
                </label>

                <input
                  id="register-name"
                  name="name"
                  type="text"
                  className="sb-auth-input"
                  placeholder="Enter your full name"
                  value={form.name}
                  onChange={handleChange}
                  maxLength={150}
                  autoComplete="name"
                  required
                />
              </div>

              <div className="sb-form-group">
                <label htmlFor="register-email">
                  <Mail size={14} />
                  Email address
                </label>

                <input
                  id="register-email"
                  name="email"
                  type="email"
                  className="sb-auth-input"
                  placeholder="name@company.com"
                  value={form.email}
                  onChange={handleChange}
                  maxLength={150}
                  autoComplete="email"
                  required
                />
              </div>

              <div className="sb-form-group">
                <label htmlFor="register-business">
                  <Building2 size={14} />
                  Business name
                </label>

                <input
                  id="register-business"
                  name="businessName"
                  type="text"
                  className="sb-auth-input"
                  placeholder="Enter your business name"
                  value={form.businessName}
                  onChange={handleChange}
                  maxLength={150}
                  required
                />
              </div>

              <div className="sb-form-group">
                <label htmlFor="register-password">
                  <LockKeyhole size={14} />
                  Password
                </label>

                <div className="sb-password-wrapper">
                  <input
                    id="register-password"
                    name="password"
                    type={showPassword ? 'text' : 'password'}
                    className="sb-auth-input"
                    placeholder="Minimum 8 characters"
                    value={form.password}
                    onChange={handleChange}
                    minLength={8}
                    maxLength={72}
                    autoComplete="new-password"
                    required
                  />

                  <button
                    type="button"
                    className="sb-password-toggle"
                    onClick={() => setShowPassword(!showPassword)}
                    aria-label={
                      showPassword ? 'Hide password' : 'Show password'
                    }
                  >
                    {showPassword
                      ? <EyeOff size={18} />
                      : <Eye size={18} />}
                  </button>
                </div>

                <span className="sb-password-hint">
                  Use at least 8 characters.
                </span>
              </div>

              <button
                type="submit"
                className="sb-auth-submit"
                disabled={loading}
              >
                {loading ? (
                  <>
                    <span className="spinner-border spinner-border-sm" />
                    Creating account...
                  </>
                ) : (
                  <>
                    Create business account
                    <ArrowRight size={18} />
                  </>
                )}
              </button>
            </form>

            <div className="sb-auth-register sb-register-login">
              <p>Already have an account?</p>
              <Link to="/login">
                Sign in to your workspace <ArrowRight size={16} />
              </Link>
            </div>

            <div className="sb-auth-security">
              <ShieldCheck size={16} />
              <span>Your account details are handled securely.</span>
            </div>
          </div>

          <div className="sb-auth-copyright">
            © {new Date().getFullYear()} SmartBill 360. All rights reserved.
          </div>
        </section>
      </motion.div>
    </main>
  );
}
