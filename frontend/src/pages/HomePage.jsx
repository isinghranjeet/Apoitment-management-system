import { Link } from 'react-router-dom';
import { FiArrowDown, FiArrowUpRight, FiCalendar, FiHeart, FiShield, FiUsers } from 'react-icons/fi';
import { useEffect, useState } from 'react';
import { api, getApiError } from '../api/client.js';
import DoctorCard from '../components/DoctorCard.jsx';
import LoadingState from '../components/LoadingState.jsx';
import Notice from '../components/Notice.jsx';

const care = [
  { icon: FiHeart, title: 'Care that sees all of you', copy: 'Your health story is unique. We take the time to understand the whole picture.' },
  { icon: FiCalendar, title: 'More time, less waiting', copy: 'Flexible appointments and thoughtful follow-ups that fit real life.' },
  { icon: FiShield, title: 'Expertise, with empathy', copy: 'Experienced clinicians who make the complex feel clear and human.' },
];

export default function HomePage() {
  const [doctors, setDoctors] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    let active = true;
    api.get('/doctors')
      .then(({ data }) => { if (active) setDoctors(data.slice(0, 3)); })
      .catch((reason) => { if (active) setError(getApiError(reason)); })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, []);

  return (
    <>
      <section className="hero-section">
        <div className="hero-content">
          <div className="hero-kicker"><span className="kicker-line" /> A different kind of healthcare</div>
          <h1>Care that fits<br />your <span>life.</span></h1>
          <p>Expert care, thoughtful people, and a little more time to focus on what matters: you.</p>
          <div className="hero-actions">
            <Link to="/doctors" className="btn btn-primary btn-large">Find your doctor <FiArrowUpRight /></Link>
            <Link to="/about" className="text-link">Get to know us <FiArrowUpRight /></Link>
          </div>
          <div className="hero-trust">
            <div className="trust-avatars"><span>J</span><span>M</span><span>A</span><span>+</span></div>
            <div><strong>Good care feels different.</strong><span>Come see for yourself.</span></div>
          </div>
        </div>
        <div className="hero-visual" aria-label="Illustration of a welcoming healthcare team">
          <div className="hero-backdrop" />
          <div className="hero-image-figure">
            <div className="figure-hair" />
            <div className="figure-face"><span className="figure-eye eye-left" /><span className="figure-eye eye-right" /><span className="figure-smile" /></div>
            <div className="figure-neck" />
            <div className="figure-coat"><span className="coat-pocket" /><span className="coat-stethoscope" /></div>
          </div>
          <div className="hero-plant plant-one"><i /><i /><i /><i /><b /></div>
          <div className="hero-plant plant-two"><i /><i /><i /><b /></div>
          <div className="hero-float-card"><span className="float-icon"><FiCalendar /></span><span><strong>Your next chapter</strong><small>starts with a visit</small></span><FiArrowUpRight /></div>
          <div className="hero-vertical-label">PEOPLE FIRST. ALWAYS.</div>
        </div>
        <a className="hero-scroll" href="#care"><FiArrowDown /> Scroll to explore</a>
      </section>

      <section id="care" className="care-section section-wrap">
        <div className="section-intro">
          <span className="eyebrow">The Northstar difference</span>
          <h2>Healthcare should feel<br />a little more <em>human.</em></h2>
          <p>We’re building a better kind of care—one relationship, one thoughtful conversation, one person at a time.</p>
        </div>
        <div className="care-card-grid">
          {care.map(({ icon: Icon, title, copy }, index) => (
            <article className="care-card" key={title}>
              <span className={`care-icon care-icon-${index}`}><Icon /></span>
              <span className="care-number">0{index + 1}</span>
              <h3>{title}</h3><p>{copy}</p>
              <span className="care-card-rule" />
            </article>
          ))}
        </div>
      </section>

      <section className="home-stat-band">
        <div className="stat-band-copy"><span className="eyebrow eyebrow-light">Care is personal</span><h2>Better care begins<br />with <em>being heard.</em></h2></div>
        <div className="stat-band-items"><div><FiUsers /><strong>A team that listens</strong><span>Real conversations, not quick checklists.</span></div><div><FiShield /><strong>Care you can trust</strong><span>Thoughtful expertise, every step of the way.</span></div></div>
      </section>

      <section className="featured-section section-wrap">
        <div className="section-topline"><div><span className="eyebrow">Your care team</span><h2>Good people.<br /><em>Great care.</em></h2></div><Link to="/doctors" className="btn btn-outline">Meet our doctors <FiArrowUpRight /></Link></div>
        {error && <Notice>{error}</Notice>}
        {loading ? <LoadingState label="Meeting your care team…" /> : doctors.length ? (
          <div className="doctor-grid">{doctors.map((doctor, index) => <DoctorCard doctor={doctor} index={index} key={doctor.id} />)}</div>
        ) : !error ? <div className="inline-empty"><strong>Our care team is growing.</strong><span>Check back soon to meet our doctors.</span></div> : null}
      </section>

      <section className="home-cta">
        <div className="home-cta-mark"><span /><span /><span /></div>
        <span className="eyebrow eyebrow-light">A good first step</span>
        <h2>Let’s find care<br />that feels <em>right.</em></h2>
        <Link to="/doctors" className="btn btn-light btn-large">Find your doctor <FiArrowUpRight /></Link>
      </section>
    </>
  );
}
