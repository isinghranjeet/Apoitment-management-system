import { useState } from 'react';
import { Link, NavLink, Outlet } from 'react-router-dom';
import { FiArrowUpRight, FiMenu, FiX } from 'react-icons/fi';
import { useAuth } from '../context/AuthContext.jsx';
import { fullName } from '../utils/format.js';
import { dashboardPathForRole } from '../utils/routes.js';
import Footer from './SiteFooter.jsx';

export default function SiteLayout() {
  const { user, logout } = useAuth();
  const [menuOpen, setMenuOpen] = useState(false);
  const closeMenu = () => setMenuOpen(false);

  return (
    <div className="site-shell">
      <header className="site-header">
        <div className="site-header-inner">
          <Link to="/" className="brand" onClick={closeMenu}>
            <span className="brand-symbol"><span /><span /></span>
            <span className="brand-name">northstar<span>health</span></span>
          </Link>
          <button className="mobile-menu-toggle" type="button" onClick={() => setMenuOpen(!menuOpen)}
            aria-label={menuOpen ? 'Close navigation menu' : 'Open navigation menu'} aria-expanded={menuOpen}>
            {menuOpen ? <FiX /> : <FiMenu />}
          </button>
          <nav className={`site-nav ${menuOpen ? 'site-nav-open' : ''}`} aria-label="Main navigation">
            <NavLink to="/about" onClick={closeMenu}>Our approach</NavLink>
            <NavLink to="/doctors" onClick={closeMenu}>Find a doctor</NavLink>
            <a href="/#care" onClick={closeMenu}>Our care</a>
            {user ? (
              <>
                <Link to={dashboardPathForRole(user.role)} className="nav-account" onClick={closeMenu}>
                  {fullName(user)}
                </Link>
                <button className="btn btn-primary nav-cta" type="button" onClick={() => { logout(false); closeMenu(); }}>
                  Sign out
                </button>
              </>
            ) : (
              <>
                <Link to="/login" className="nav-login" onClick={closeMenu}>Sign in</Link>
                <Link to="/doctors" className="btn btn-primary nav-cta" onClick={closeMenu}>
                  Book a visit <FiArrowUpRight />
                </Link>
              </>
            )}
          </nav>
        </div>
      </header>
      <main className="site-main"><Outlet /></main>
      <Footer />
    </div>
  );
}
