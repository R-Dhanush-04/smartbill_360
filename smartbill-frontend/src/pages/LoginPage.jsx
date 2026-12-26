import { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { AnimatePresence, motion, useReducedMotion } from 'framer-motion';
import {
  AlertCircle,
  ArrowRight,
  BarChart3,
  Boxes,
  Eye,
  EyeOff,
  FileSpreadsheet,
  Lock,
  Mail,
  Receipt,
  ShieldCheck,
  Sparkles,
  Store,
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import '../styles/login.css';

const REMEMBERED_EMAIL_KEY = 'sb_remembered_email';

const featureSlides = [
  {
    id: 'pos',
    tab: 'POS Billing',
    tone: 'peach',
    icon: Receipt,
    title: 'Lightning-fast retail & counter billing',
    description: 'Scan barcodes, adjust quantities, calculate GST splits automatically, and collect cash, UPI, card or online payments cleanly.',
    badges: ['Barcode Ready', 'Auto GST Split', 'Walk-in Checkout'],
    previewTitle: 'Counter Ticket Preview',
    previewTag: 'GST Enabled',
    rows: [
      { label: 'Barcode Scan & Cart', value: 'Instant' },
      { label: 'CGST / SGST Split', value: 'Auto' },
      { label: 'Payment Modes', value: 'Multi-Mode' },
    ],
    bars: [42, 68, 56, 84, 72, 95],
  },
  {
    id: 'inventory',
    tab: 'Inventory',
    tone: 'lavender',
    icon: Boxes,
    title: 'Multi-branch stock & transfer control',
    description: 'Track branch inventory in real time, set low-stock alerts per product, and approve stock transfers from source to destination.',
    badges: ['Branch Stock', 'Low-Stock Guards', 'Stock Transfers'],
    previewTitle: 'Branch Stock Matrix',
    previewTag: 'Live Sync',
    rows: [
      { label: 'Stock Adjustments', value: 'Audited' },
      { label: 'Minimum Thresholds', value: 'Per Branch' },
      { label: 'Inter-Branch Flow', value: 'Tracked' },
    ],
    bars: [65, 52, 78, 60, 88, 74],
  },
  {
    id: 'gst',
    tab: 'GST & Reports',
    tone: 'blush',
    icon: FileSpreadsheet,
    title: 'Clean GST returns, P&L and exports',
    description: 'Inspect Profit & Loss statements, review GSTR-1 & GSTR-3B summaries, and download audit-ready PDF or Excel workbooks.',
    badges: ['GSTR-1 & 3B', 'Profit & Loss', 'PDF / Excel'],
    previewTitle: 'Compliance Summary',
    previewTag: 'Export Ready',
    rows: [
      { label: 'GST Tax Register', value: 'Invoice-Wise' },
      { label: 'Sales & Expense P&L', value: 'Real-Time' },
      { label: 'Workbook Downloads', value: 'PDF & XLSX' },
    ],
    bars: [50, 74, 62, 90, 82, 96],
  },
  {
    id: 'intelligence',
    tab: 'Analytics',
    tone: 'cream',
    icon: BarChart3,
    title: 'Actionable revenue & branch insights',
    description: 'Monitor daily trends, top-selling products, customer & supplier ledgers, and staff activity across every role.',
    badges: ['Role Dashboards', 'Top SKUs', 'Partner Ledgers'],
    previewTitle: 'Business Pulse',
    previewTag: 'Role Scoped',
    rows: [
      { label: 'Daily & Monthly Sales', value: 'Charted' },
      { label: 'Customer & Supplier Dues', value: 'Ledger View' },
      { label: 'Audit & Activity Trail', value: 'Verified' },
    ],
    bars: [48, 64, 79, 71, 89, 93],
  },
];

function LoginPage() {
  const navigate = useNavigate();
  const { login } = useAuth();
  const prefersReducedMotion = useReducedMotion();

  const [email, setEmail] = useState(() => localStorage.getItem(REMEMBERED_EMAIL_KEY) || '');
  const [password, setPassword] = useState('');
  const [rememberEmail, setRememberEmail] = useState(() => Boolean(localStorage.getItem(REMEMBERED_EMAIL_KEY)));
  const [showPassword, setShowPassword] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [activeSlide, setActiveSlide] = useState(0);
  const [pauseAutoplay, setPauseAutoplay] = useState(false);

  useEffect(() => {
    if (prefersReducedMotion || pauseAutoplay) {
      return undefined;
    }

    const timer = window.setInterval(() => {
      setActiveSlide((prev) => (prev + 1) % featureSlides.length);
    }, 5000);

    return () => window.clearInterval(timer);
  }, [prefersReducedMotion, pauseAutoplay]);

  const handleSubmit = async (event) => {
    event.preventDefault();
    setError('');

    const cleanEmail = email.trim();
    if (!cleanEmail || !password) {
      setError('Please enter both your email address and password.');
      return;
    }

    if (rememberEmail) {
      localStorage.setItem(REMEMBERED_EMAIL_KEY, cleanEmail);
    } else {
      localStorage.removeItem(REMEMBERED_EMAIL_KEY);
    }

    try {
      setLoading(true);
      const authData = await login({ email: cleanEmail, password });
      if (authData.platformRole === 'SUPER_ADMIN') {
        navigate('/super-admin', { replace: true });
      } else {
        navigate('/select-business', { replace: true });
      }
    } catch (err) {
      setError(err.response?.data?.message || 'Login failed. Please check your credentials.');
    } finally {
      setLoading(false);
    }
  };

  const currentSlide = featureSlides[activeSlide];
  const SlideIcon = currentSlide.icon;

  const containerMotion = prefersReducedMotion
    ? {}
    : {
      initial: { opacity: 0, y: 18 },
      animate: { opacity: 1, y: 0 },
      transition: { duration: 0.55, ease: [0.22, 1, 0.36, 1] },
    };

  const cardMotion = prefersReducedMotion
    ? {}
    : {
      initial: { opacity: 0, x: 32 },
      animate: { opacity: 1, x: 0 },
      transition: { duration: 0.58, delay: 0.08, ease: [0.22, 1, 0.36, 1] },
    };

  return (
    <div className="sb-login-page">
      <div className="sb-login-backdrop" aria-hidden="true">
        <div className="sb-login-grid" />
        <div className="sb-login-orb sb-login-orb-peach" />
        <div className="sb-login-orb sb-login-orb-lavender" />
        <div className="sb-login-orb sb-login-orb-blush" />
      </div>

      <div className="sb-login-shell">
        <motion.section className="sb-login-showcase" {...containerMotion}>
          <div className="sb-login-brand">
            <div className="sb-login-logo-mark">
              <Store size={20} />
            </div>
            <div>
              <div className="sb-login-brand-name">SmartBill 360</div>
              <div className="sb-login-brand-tag">Commercial Billing & Operations</div>
            </div>
          </div>

          <div className="sb-login-hero">
            <span className="sb-login-eyebrow">
              <Sparkles size={13} />
              Smart Commerce Workspace
            </span>
            <h1 className="sb-login-headline">
              Run <span className="sb-login-headline-accent">POS, inventory & GST</span> from one calm workspace.
            </h1>
            <p className="sb-login-lead">
              Built for retail counters, multi-branch teams, and finance leaders who need fast billing, accurate stock movement, and instant GST visibility.
            </p>
          </div>

          <div
            className="sb-showcase-stage"
            onMouseEnter={() => setPauseAutoplay(true)}
            onMouseLeave={() => setPauseAutoplay(false)}
          >
            <div className="sb-showcase-header">
              <div className="sb-showcase-tabs" role="tablist" aria-label="SmartBill 360 highlights">
                {featureSlides.map((slide, idx) => (
                  <button
                    key={slide.id}
                    type="button"
                    role="tab"
                    aria-selected={activeSlide === idx}
                    className={`sb-showcase-tab ${activeSlide === idx ? 'active' : ''}`}
                    onClick={() => setActiveSlide(idx)}
                  >
                    {slide.tab}
                  </button>
                ))}
              </div>

              <div className="sb-showcase-progress">
                {featureSlides.map((slide, idx) => (
                  <button
                    key={slide.id}
                    type="button"
                    aria-label={`Show ${slide.tab}`}
                    className={`sb-showcase-dot ${activeSlide === idx ? 'active' : ''}`}
                    onClick={() => setActiveSlide(idx)}
                  />
                ))}
              </div>
            </div>

            <div className="sb-showcase-body">
              <AnimatePresence mode="wait">
                <motion.div
                  key={currentSlide.id}
                  className={`sb-slide-card tone-${currentSlide.tone}`}
                  initial={prefersReducedMotion ? false : { opacity: 0, x: 18 }}
                  animate={{ opacity: 1, x: 0 }}
                  exit={prefersReducedMotion ? undefined : { opacity: 0, x: -18 }}
                  transition={{ duration: 0.32, ease: 'easeOut' }}
                >
                  <div className="sb-slide-info">
                    <div className="sb-slide-icon-wrap">
                      <SlideIcon size={21} />
                    </div>
                    <h2 className="sb-slide-title">{currentSlide.title}</h2>
                    <p className="sb-slide-desc">{currentSlide.description}</p>
                    <div className="sb-slide-badges">
                      {currentSlide.badges.map((badge) => (
                        <span key={badge} className="sb-slide-pill">{badge}</span>
                      ))}
                    </div>
                  </div>

                  <div className="sb-slide-preview" aria-hidden="true">
                    <div className="sb-preview-top">
                      <span>{currentSlide.previewTitle}</span>
                      <span className="sb-preview-tag">{currentSlide.previewTag}</span>
                    </div>
                    <div className="sb-preview-bars">
                      {currentSlide.rows.map((row) => (
                        <div key={row.label} className="sb-preview-row">
                          <span>{row.label}</span>
                          <span>{row.value}</span>
                        </div>
                      ))}
                    </div>
                    <div className="sb-preview-chart">
                      {currentSlide.bars.map((height, idx) => (
                        <span
                          key={idx}
                          className={`sb-preview-col ${idx % 2 === 1 ? 'alt' : ''}`}
                          style={{ height: `${height}%` }}
                        />
                      ))}
                    </div>
                  </div>
                </motion.div>
              </AnimatePresence>
            </div>
          </div>

          <div className="sb-login-capabilities">
            <span className="sb-capability-chip"><ShieldCheck size={16} /> JWT & Role-Scoped Access</span>
            <span className="sb-capability-chip"><Receipt size={16} /> Fast Thermal & Tax Invoices</span>
            <span className="sb-capability-chip"><BarChart3 size={16} /> Live P&L & GST Exports</span>
          </div>
        </motion.section>

        <motion.section className="sb-login-panel" {...cardMotion}>
          <div className="sb-login-card">
            <div className="sb-login-card-header">
              <span className="sb-login-card-badge">
                <ShieldCheck size={13} /> Secure Workspace Sign In
              </span>
              <h2 className="sb-login-card-title">Welcome back</h2>
              <p className="sb-login-card-subtitle">Enter your account credentials to continue to SmartBill 360.</p>
            </div>

            <AnimatePresence>
              {error && (
                <motion.div
                  className="sb-login-error"
                  role="alert"
                  initial={prefersReducedMotion ? false : { opacity: 0, y: -6 }}
                  animate={{ opacity: 1, y: 0 }}
                  exit={prefersReducedMotion ? undefined : { opacity: 0, y: -6 }}
                >
                  <AlertCircle size={18} style={{ flexShrink: 0, marginTop: 1 }} />
                  <span>{error}</span>
                </motion.div>
              )}
            </AnimatePresence>

            <form className="sb-login-form" onSubmit={handleSubmit} noValidate>
              <div className="sb-login-field">
                <label htmlFor="login-email">Email Address</label>
                <div className="sb-login-input-wrap">
                  <Mail size={17} className="sb-login-input-icon" />
                  <input
                    id="login-email"
                    type="email"
                    className="sb-login-input"
                    value={email}
                    onChange={(e) => setEmail(e.target.value)}
                    placeholder="name@company.com"
                    autoComplete="username"
                    maxLength={150}
                    required
                  />
                </div>
              </div>

              <div className="sb-login-field">
                <div className="sb-login-label-row">
                  <label htmlFor="login-password">Password</label>
                </div>
                <div className="sb-login-input-wrap">
                  <Lock size={17} className="sb-login-input-icon" />
                  <input
                    id="login-password"
                    type={showPassword ? 'text' : 'password'}
                    className="sb-login-input"
                    value={password}
                    onChange={(e) => setPassword(e.target.value)}
                    placeholder="Enter your password"
                    autoComplete="current-password"
                    maxLength={72}
                    required
                  />
                  <button
                    type="button"
                    className="sb-login-eye-btn"
                    onClick={() => setShowPassword((prev) => !prev)}
                    aria-label={showPassword ? 'Hide password' : 'Show password'}
                  >
                    {showPassword ? <EyeOff size={17} /> : <Eye size={17} />}
                  </button>
                </div>
              </div>

              <div className="sb-login-meta-row">
                <label className="sb-login-remember">
                  <input
                    type="checkbox"
                    checked={rememberEmail}
                    onChange={(e) => setRememberEmail(e.target.checked)}
                  />
                  <span>Remember my email</span>
                </label>
                <Link to="/forgot-password" className="sb-login-link">Forgot password?</Link>
              </div>

              <button type="submit" className="sb-login-submit" disabled={loading}>
                {loading ? (
                  <>
                    <span className="spinner-border spinner-border-sm" role="status" aria-hidden="true" />
                    <span>Signing in...</span>
                  </>
                ) : (
                  <>
                    <span>Sign In to Workspace</span>
                    <ArrowRight size={17} />
                  </>
                )}
              </button>
            </form>

            <div className="sb-login-divider">New to SmartBill 360?</div>

            <div className="sb-login-footer">
              <Link to="/register" className="sb-login-register-btn">
                Create your business account
                <ArrowRight size={15} />
              </Link>
              <p className="sb-login-security-note">
                Supports Owner, Manager, Cashier and Super Admin accounts seamlessly.
              </p>
            </div>
          </div>
        </motion.section>
      </div>
    </div>
  );
}

export default LoginPage;
