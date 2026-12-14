import { Link } from 'react-router-dom';
import { FiArrowUpRight, FiInstagram, FiLinkedin } from 'react-icons/fi';

export default function SiteFooter() {
  return (
    <footer className="site-footer">
      <div className="footer-main">
        <div className="footer-brand-block">
          <Link to="/" className="brand footer-brand">
            <span className="brand-symbol"><span /><span /></span>
            <span className="brand-name">northstar<span>health</span></span>
          </Link>
          <p>Better care starts with feeling heard. We’re here for your whole health journey.</p>
          <div className="footer-socials">
            <a href="https://www.instagram.com/" aria-label="Instagram"><FiInstagram /></a>
            <a href="https://www.linkedin.com/" aria-label="LinkedIn"><FiLinkedin /></a>
          </div>
        </div>
        <div className="footer-column"><span className="footer-heading">Explore</span><Link to="/about">Our approach</Link><Link to="/doctors">Find a doctor</Link><a href="/#care">Specialties</a></div>
        <div className="footer-column"><span className="footer-heading">Your care</span><Link to="/login">Patient portal</Link><Link to="/login">Appointments</Link><a href="mailto:hello@northstar.health">Get in touch</a></div>
        <div className="footer-contact"><span className="footer-heading">Here when you need us</span><strong>(555) 014-2020</strong><span>Mon–Fri, 8am–6pm</span><a href="mailto:hello@northstar.health">hello@northstar.health <FiArrowUpRight /></a></div>
      </div>
      <div className="footer-bottom"><span>© {new Date().getFullYear()} Northstar Health. Care, made personal.</span><span>For emergencies, please call 911.</span></div>
    </footer>
  );
}
