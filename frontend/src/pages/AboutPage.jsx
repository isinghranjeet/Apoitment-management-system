import { Link } from 'react-router-dom';
import { FiArrowUpRight, FiHeart, FiUsers, FiCompass } from 'react-icons/fi';

export default function AboutPage() {
  return (
    <div className="editorial-page">
      <section className="editorial-hero">
        <span className="eyebrow">A better kind of healthcare</span>
        <h1>Care is a<br /><em>human thing.</em></h1>
        <p>Healthcare should leave you feeling understood, supported, and confident in what comes next. That’s the experience we’re here to create.</p>
        <Link to="/doctors" className="btn btn-primary btn-large">Meet your care team <FiArrowUpRight /></Link>
        <div className="editorial-art"><div className="editorial-disc"><FiHeart /></div><div className="editorial-orbit" /><span>PEOPLE FIRST · ALWAYS</span></div>
      </section>
      <section className="editorial-story section-wrap">
        <div className="story-label"><span className="eyebrow">Why Northstar</span><span className="story-index">01 / OUR APPROACH</span></div>
        <div className="story-copy"><h2>We believe feeling better starts with <em>feeling heard.</em></h2>
          <p>Too often, care moves faster than the people it’s meant to serve. We’re changing that. At Northstar, every visit begins with listening—and every care plan is shaped around your life, not just a chart.</p>
          <p>We bring thoughtful, experienced clinicians together with a warm, clear experience, so you can spend less time navigating healthcare and more time living well.</p>
        </div>
      </section>
      <section className="values-section">
        <div className="section-wrap"><div className="values-heading"><span className="eyebrow eyebrow-light">What guides us</span><h2>Good care has<br /><em>good values.</em></h2></div>
          <div className="values-grid"><article><FiHeart /><span>01</span><h3>Start with empathy</h3><p>We listen without rushing, meet you where you are, and treat every question like it matters.</p></article>
            <article><FiUsers /><span>02</span><h3>Make it personal</h3><p>Your goals, your life, your voice. Care decisions are better when we make them together.</p></article>
            <article><FiCompass /><span>03</span><h3>Keep it clear</h3><p>We make space for the right conversations and explain your next steps in plain language.</p></article></div>
        </div>
      </section>
      <section className="about-cta"><span className="eyebrow">Ready when you are</span><h2>Let’s make your<br /><em>next visit different.</em></h2><Link to="/doctors" className="btn btn-primary">Find a doctor <FiArrowUpRight /></Link></section>
    </div>
  );
}
