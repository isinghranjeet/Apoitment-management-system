import { useState } from 'react';
import { FiVideo } from 'react-icons/fi';
import { api, getApiError } from '../api/client.js';

export default function VideoCallButton({ appointmentId }) {
  const [joinUrl, setJoinUrl] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  async function prepareVisit() {
    setLoading(true);
    setError('');
    try {
      const { data } = await api.post(`/appointments/${appointmentId}/video-call`);
      setJoinUrl(data.joinUrl);
    } catch (failure) {
      setError(getApiError(failure));
    } finally {
      setLoading(false);
    }
  }

  if (joinUrl) {
    return <a className="text-button" href={joinUrl} target="_blank" rel="noopener noreferrer">
      <FiVideo /> Open video visit
    </a>;
  }

  return <span className="video-call-action">
    <button className="text-button" type="button" onClick={prepareVisit} disabled={loading}>
      <FiVideo /> {loading ? 'Preparing…' : 'Prepare video visit'}
    </button>
    {error && <span className="video-call-error" role="alert">{error}</span>}
  </span>;
}
