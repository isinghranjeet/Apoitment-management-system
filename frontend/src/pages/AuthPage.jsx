import { useState } from 'react';
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom';
import { FiArrowLeft, FiArrowUpRight, FiEye, FiEyeOff, FiHeart, FiShield } from 'react-icons/fi';
import { useAuth } from '../context/AuthContext.jsx';
import { useToast } from '../context/ToastContext.jsx';
import { getApiError } from '../api/client.js';
import { localDateValue } from '../utils/format.js';
import { dashboardPathForRole } from '../utils/routes.js';
import Notice from '../components/Notice.jsx';

function AuthBrand() {
  return <Link to="/" className="brand"><span className="brand-symbol"><span /><span /></span><span className="brand-name">northstar<span>health</span></span></Link>;
}

export function LoginPage() {
  const { user, login } = useAuth();
  const location = useLocation();
  const navigate = useNavigate();
  const { notify } = useToast();
  const [form, setForm] = useState({ email: '', password: '' });
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  if (user) return <Navigate to={dashboardPathForRole(user.role)} replace />;

  async function submit(event) {
    event.preventDefault();
    setError('');
    setLoading(true);
    try {
      const signedInUser = await login({ email: form.email.trim(), password: form.password });
      notify(`Welcome back, ${signedInUser.firstName}.`);
      const from = location.state?.from;
      navigate(from?.startsWith('/') && !from.startsWith('//') ? from : dashboardPathForRole(signedInUser.role), { replace: true });
    } catch (failure) {
      setError(getApiError(failure));
    } finally {
      setLoading(false);
    }
  }

  return <AuthShell heading="Welcome back." subtitle="Good to see you again. Sign in to pick up where you left off.">
    {location.state?.message && <Notice tone="success">{location.state.message}</Notice>}
    {error && <Notice>{error}</Notice>}
    <form className="auth-form" onSubmit={submit}>
      <label htmlFor="email">Email address</label>
      <input id="email" type="email" autoComplete="email" placeholder="you@example.com" value={form.email}
        onChange={(event) => setForm({ ...form, email: event.target.value })} required />
      <div className="form-label-row"><label htmlFor="password">Password</label></div>
      <PasswordInput value={form.password} onChange={(password) => setForm({ ...form, password })} />
      <button className="btn btn-primary btn-full auth-submit" type="submit" disabled={loading}>
        {loading ? 'Signing in…' : 'Sign in'} <FiArrowUpRight />
      </button>
    </form>
    <p className="auth-switch">New to Northstar? <Link to="/register">Create an account</Link></p>
    <p className="auth-security"><FiShield /> Your information is private and secure.</p>
  </AuthShell>;
}

export function RegisterPage() {
  const { user, register } = useAuth();
  const navigate = useNavigate();
  const { notify } = useToast();
  const [form, setForm] = useState({ firstName: '', lastName: '', email: '', password: '', dateOfBirth: '', phoneNumber: '' });
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  if (user) return <Navigate to={dashboardPathForRole(user.role)} replace />;

  async function submit(event) {
    event.preventDefault();
    setError('');
    setLoading(true);
    try {
      const payload = {
        ...form,
        firstName: form.firstName.trim(),
        lastName: form.lastName.trim(),
        email: form.email.trim(),
        dateOfBirth: form.dateOfBirth || null,
        phoneNumber: form.phoneNumber.trim() || null,
      };
      await register(payload);
      notify('Your patient account is ready. Sign in to book your first visit.');
      navigate('/login', { replace: true, state: { message: 'Your account has been created. Please sign in.' } });
    } catch (failure) {
      setError(getApiError(failure));
    } finally {
      setLoading(false);
    }
  }

  return <AuthShell heading="Care starts here." subtitle="Create your account and take the first step towards feeling your best.">
    {error && <Notice>{error}</Notice>}
    <form className="auth-form registration-form" onSubmit={submit}>
      <div className="form-two-column">
        <div><label htmlFor="firstName">First name</label><input id="firstName" autoComplete="given-name" maxLength="80" value={form.firstName} onChange={(event) => setForm({ ...form, firstName: event.target.value })} required /></div>
        <div><label htmlFor="lastName">Last name</label><input id="lastName" autoComplete="family-name" maxLength="80" value={form.lastName} onChange={(event) => setForm({ ...form, lastName: event.target.value })} required /></div>
      </div>
      <label htmlFor="registerEmail">Email address</label>
      <input id="registerEmail" type="email" autoComplete="email" maxLength="254" placeholder="you@example.com" value={form.email} onChange={(event) => setForm({ ...form, email: event.target.value })} required />
      <label htmlFor="registerPassword">Create a password</label>
      <PasswordInput id="registerPassword" value={form.password} onChange={(password) => setForm({ ...form, password })} minLength="12" maxLength="72" />
      <span className="field-hint">Use at least 12 characters.</span>
      <div className="form-two-column">
        <div><label htmlFor="dateOfBirth">Date of birth <span className="optional-label">Optional</span></label><input id="dateOfBirth" type="date" max={localDateValue(new Date())} value={form.dateOfBirth} onChange={(event) => setForm({ ...form, dateOfBirth: event.target.value })} /></div>
        <div><label htmlFor="phoneNumber">Phone <span className="optional-label">Optional</span></label><input id="phoneNumber" type="tel" maxLength="20" autoComplete="tel" value={form.phoneNumber} onChange={(event) => setForm({ ...form, phoneNumber: event.target.value })} /></div>
      </div>
      <button className="btn btn-primary btn-full auth-submit" type="submit" disabled={loading}>
        {loading ? 'Creating your account…' : 'Create patient account'} <FiArrowUpRight />
      </button>
    </form>
    <p className="auth-switch">Already with us? <Link to="/login">Sign in</Link></p>
    <p className="auth-security"><FiShield /> Your information is private and secure.</p>
  </AuthShell>;
}

function PasswordInput({ id = 'password', value, onChange, minLength, maxLength }) {
  const [visible, setVisible] = useState(false);
  return <div className="password-input"><input id={id} type={visible ? 'text' : 'password'} autoComplete={id === 'password' ? 'current-password' : 'new-password'}
    value={value} onChange={(event) => onChange(event.target.value)} minLength={minLength} maxLength={maxLength} required />
    <button type="button" onClick={() => setVisible(!visible)} aria-label={visible ? 'Hide password' : 'Show password'}>{visible ? <FiEyeOff /> : <FiEye />}</button>
  </div>;
}

function AuthShell({ heading, subtitle, children }) {
  return <div className="auth-page">
    <div className="auth-aside">
      <AuthBrand />
      <Link to="/" className="auth-back"><FiArrowLeft /> Back to Northstar</Link>
      <div className="auth-aside-copy"><span className="eyebrow eyebrow-light">Care, made personal</span>
        <h2>Feel like<br />yourself, <em>again.</em></h2>
        <p>Thoughtful people. Expert care. A little more time to focus on what matters: you.</p>
      </div>
      <div className="auth-aside-note"><FiHeart /><span>Good care starts with a good conversation.</span></div>
      <div className="auth-aside-orb" />
    </div>
    <div className="auth-main"><section className="auth-card">
      <span className="auth-mobile-brand"><AuthBrand /></span>
      <span className="eyebrow">Your Northstar account</span><h1>{heading}</h1><p className="auth-subtitle">{subtitle}</p>
      {children}
    </section><span className="auth-copyright">© {new Date().getFullYear()} Northstar Health</span></div>
  </div>;
}
