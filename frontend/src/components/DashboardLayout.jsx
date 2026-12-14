import { Navigate, NavLink, Outlet, useLocation } from 'react-router-dom';
import { FiActivity, FiArrowUpRight, FiBell, FiCalendar, FiGrid, FiHeart, FiLogOut, FiMenu, FiMessageCircle, FiSettings, FiUsers, FiX } from 'react-icons/fi';
import { useState } from 'react';
import { useAuth } from '../context/AuthContext.jsx';
import { fullName } from '../utils/format.js';
import { dashboardPathForRole } from '../utils/routes.js';

const navigation = {
  PATIENT: [
    { to: '/patient/dashboard', label: 'Overview', icon: FiGrid, end: true },
    { to: '/doctors', label: 'Find a doctor', icon: FiHeart },
    { to: '/patient/records', label: 'Medical records', icon: FiActivity },
    { to: '/patient/prescriptions', label: 'Prescriptions', icon: FiHeart },
    { to: '/patient/symptom-checker', label: 'Symptom checker', icon: FiMessageCircle },
    { to: '/patient/notifications', label: 'Notifications', icon: FiBell },
  ],
  DOCTOR: [
    { to: '/doctor/dashboard', label: 'Appointments', icon: FiCalendar, end: true },
    { to: '/doctor/availability', label: 'My availability', icon: FiActivity },
    { to: '/doctor/notifications', label: 'Notifications', icon: FiBell },
  ],
  ADMIN: [
    { to: '/admin/dashboard', label: 'Overview', icon: FiGrid, end: true },
    { to: '/admin/doctors', label: 'Doctors', icon: FiHeart },
    { to: '/admin/patients', label: 'Patients', icon: FiUsers },
    { to: '/admin/specializations', label: 'Specialties', icon: FiSettings },
    { to: '/admin/appointments', label: 'Appointments', icon: FiCalendar },
    { to: '/admin/notifications', label: 'Notifications', icon: FiBell },
  ],
};

const roleTitles = { PATIENT: 'Patient portal', DOCTOR: 'Doctor workspace', ADMIN: 'Admin console' };

export default function DashboardLayout({ allowedRole }) {
  const { user, logout } = useAuth();
  const [sidebarOpen, setSidebarOpen] = useState(false);
  const location = useLocation();

  if (!user || user.role !== allowedRole) {
    const destination = user ? dashboardPathForRole(user.role) : '/login';
    return <Navigate to={destination} replace state={{ from: location.pathname }} />;
  }
  const links = navigation[allowedRole];

  return (
    <div className="portal-shell">
      {sidebarOpen && <button className="sidebar-backdrop" onClick={() => setSidebarOpen(false)} aria-label="Close dashboard menu" />}
      <aside className={`portal-sidebar ${sidebarOpen ? 'portal-sidebar-open' : ''}`}>
        <NavLink to="/" className="brand portal-brand" onClick={() => setSidebarOpen(false)}>
          <span className="brand-symbol"><span /><span /></span><span className="brand-name">northstar<span>health</span></span>
        </NavLink>
        <div className="portal-sidebar-label">{roleTitles[allowedRole]}</div>
        <nav className="portal-nav" aria-label="Dashboard navigation">
          {links.map(({ to, label, icon: Icon, end }) => (
            <NavLink to={to} end={end} key={to} onClick={() => setSidebarOpen(false)}>
              <Icon /><span>{label}</span>{label === 'Find a doctor' && <FiArrowUpRight className="portal-nav-external" />}
            </NavLink>
          ))}
        </nav>
        <div className="portal-sidebar-bottom">
          <div className="portal-help-card"><span className="portal-help-icon"><FiHeart /></span><strong>Here for you</strong><span>Questions about your care?</span><a href="mailto:hello@northstar.health">Talk to our team <FiArrowUpRight /></a></div>
          <button type="button" className="portal-signout" onClick={() => logout()}><FiLogOut /> Sign out</button>
        </div>
      </aside>
      <div className="portal-content">
        <header className="portal-topbar">
          <button type="button" className="portal-menu-button" onClick={() => setSidebarOpen(true)} aria-label="Open dashboard menu"><FiMenu /></button>
          <span className="portal-topbar-context">{roleTitles[allowedRole]}</span>
          <div className="portal-user"><span className="portal-user-avatar">{user.firstName?.[0]}{user.lastName?.[0]}</span><span><strong>{fullName(user)}</strong><small>{allowedRole.toLowerCase()}</small></span></div>
          <button type="button" className="portal-mobile-close" onClick={() => setSidebarOpen(false)} aria-label="Close dashboard menu"><FiX /></button>
        </header>
        <main className="portal-main"><Outlet /></main>
      </div>
    </div>
  );
}
