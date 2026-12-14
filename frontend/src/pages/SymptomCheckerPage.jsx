import { useState } from 'react';
import { Link } from 'react-router-dom';
import { FiAlertCircle, FiArrowUpRight, FiMessageCircle } from 'react-icons/fi';
import { api, getApiError } from '../api/client.js';
import Notice from '../components/Notice.jsx';
import PageHeading from '../components/PageHeading.jsx';

export default function SymptomCheckerPage() {
  const [symptoms, setSymptoms] = useState('');
  const [result, setResult] = useState(null);
  const [error, setError] = useState('');
  const [checking, setChecking] = useState(false);

  async function checkSymptoms(event) {
    event.preventDefault();
    setChecking(true);
    setError('');
    setResult(null);
    try {
      const { data } = await api.post('/ai/symptom-check', { symptoms: symptoms.trim() });
      setResult(data);
    } catch (failure) {
      setError(getApiError(failure));
    } finally {
      setChecking(false);
    }
  }

  return <div className="dashboard-page">
    <PageHeading eyebrow="Patient support" title="Symptom checker"
      description="Get cautious, general information and help finding a relevant specialty." />
    <section className="dashboard-panel ai-checker-panel">
      <div className="panel-heading"><div><span className="eyebrow">AI-assisted guidance</span><h2>What would you like help with?</h2></div>
        <span className="panel-icon"><FiMessageCircle /></span></div>
      <p className="ai-privacy-note">Do not include your name, contact details, address, or other identifying information. Submitting sends your symptom text to the configured AI provider.</p>
      <form className="dashboard-form" onSubmit={checkSymptoms}>
        <label htmlFor="symptom-description">Describe your symptoms</label>
        <textarea id="symptom-description" maxLength="2000" rows="6" required value={symptoms}
          onChange={(event) => setSymptoms(event.target.value)} placeholder="For example: I have had a mild sore throat since yesterday." />
        <span className="form-note">Up to 2,000 characters. This tool does not diagnose conditions or prescribe treatment.</span>
        <button type="submit" className="btn btn-primary" disabled={checking || !symptoms.trim()}>
          <FiMessageCircle /> {checking ? 'Checking…' : 'Get general guidance'}
        </button>
      </form>
      {error && <Notice>{error}</Notice>}
      {result && <section className="ai-checker-result" aria-live="polite">
        <h2><FiAlertCircle /> General guidance</h2>
        <p>{result.generalGuidance}</p>
        {result.recommendedSpecialization && <div className="ai-specialty-recommendation">
          <div><span className="eyebrow">Specialty to explore</span><h3>{result.recommendedSpecialization}</h3>
            <p>{result.recommendationReason}</p></div>
          <Link className="btn btn-outline" to={`/doctors?specialization=${encodeURIComponent(result.recommendedSpecialization)}`}>
            Browse doctors <FiArrowUpRight />
          </Link>
        </div>}
        <p className="ai-checker-disclaimer">{result.disclaimer}</p>
      </section>}
    </section>
  </div>;
}
