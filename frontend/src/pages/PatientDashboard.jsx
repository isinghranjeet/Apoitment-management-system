import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import { FiArrowUpRight, FiCalendar, FiClock, FiEdit2, FiHeart, FiRefreshCw, FiUser } from 'react-icons/fi';
import { api, getApiError } from '../api/client.js';
import { useToast } from '../context/ToastContext.jsx';
import { canCancelAppointment, formatDate, formatTime, fullName, isUpcomingAppointment, localDateValue } from '../utils/format.js';
import EmptyState from '../components/EmptyState.jsx';
import LoadingState from '../components/LoadingState.jsx';
import Notice from '../components/Notice.jsx';
import PageHeading from '../components/PageHeading.jsx';
import StatusBadge from '../components/StatusBadge.jsx';
import VideoCallButton from '../components/VideoCallButton.jsx';
import AppointmentPaymentButton from '../components/AppointmentPaymentButton.jsx';

export default function PatientDashboard() {
  const { notify } = useToast();
  const [profile, setProfile] = useState(null);
  const [appointments, setAppointments] = useState([]);
  const [reviewedAppointments, setReviewedAppointments] = useState([]);
  const [waitlist, setWaitlist] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [cancelling, setCancelling] = useState(null);
  const [showHistory, setShowHistory] = useState(false);
  const [editingProfile, setEditingProfile] = useState(false);
  const [profileForm, setProfileForm] = useState({ firstName: '', lastName: '', dateOfBirth: '', phoneNumber: '' });
  const [savingProfile, setSavingProfile] = useState(false);

  const refresh = useCallback(async () => {
    setError('');
    try {
      const [profileResponse, appointmentResponse, waitlistResponse, reviewsResponse] = await Promise.all([
        api.get('/patients/me'),
        api.get('/patients/me/appointments'),
        api.get('/patients/me/waitlist'),
        api.get('/patients/me/reviews'),
      ]);
      setProfile(profileResponse.data);
      setAppointments(appointmentResponse.data);
      setWaitlist(waitlistResponse.data);
      setReviewedAppointments(reviewsResponse.data.map((review) => review.appointmentId));
    } catch (failure) {
      setError(getApiError(failure));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => { refresh(); }, [refresh]);

  const upcoming = useMemo(() => appointments
    .filter(isUpcomingAppointment)
    .sort((a, b) => new Date(`${a.date}T${a.startTime}`) - new Date(`${b.date}T${b.startTime}`)), [appointments]);
  const history = useMemo(() => appointments
    .filter((appointment) => !isUpcomingAppointment(appointment))
    .sort((a, b) => new Date(`${b.date}T${b.startTime}`) - new Date(`${a.date}T${a.startTime}`)), [appointments]);

  async function cancel(appointment) {
    if (!window.confirm(`Cancel your ${formatDate(appointment.date)} visit with Dr. ${fullName({ firstName: appointment.doctorFirstName, lastName: appointment.doctorLastName })}?`)) return;
    setCancelling(appointment.id);
    setError('');
    try {
      await api.patch(`/appointments/${appointment.id}/cancel`);
      notify('Your appointment has been cancelled.');
      await refresh();
    } catch (failure) {
      setError(getApiError(failure));
    } finally {
      setCancelling(null);
    }
  }

  function startProfileEdit() {
    setProfileForm({
      firstName: profile.firstName,
      lastName: profile.lastName,
      dateOfBirth: profile.dateOfBirth || '',
      phoneNumber: profile.phoneNumber || '',
    });
    setEditingProfile(true);
  }

  async function saveProfile(event) {
    event.preventDefault();
    setSavingProfile(true);
    setError('');
    try {
      const { data } = await api.patch('/patients/me', {
        ...profileForm,
        firstName: profileForm.firstName.trim(),
        lastName: profileForm.lastName.trim(),
        dateOfBirth: profileForm.dateOfBirth || null,
        phoneNumber: profileForm.phoneNumber.trim() || null,
      });
      setProfile(data);
      setEditingProfile(false);
      notify('Your profile has been updated.');
    } catch (failure) {
      setError(getApiError(failure));
    } finally {
      setSavingProfile(false);
    }
  }

  async function leaveWaitlist(entry) {
    try {
      await api.delete(`/patients/me/waitlist/${entry.id}`);
      setWaitlist((items) => items.filter((item) => item.id !== entry.id));
      notify('You have left the appointment waitlist.');
    } catch (failure) {
      setError(getApiError(failure));
    }
  }

  function reviewSaved(appointmentId) {
    setReviewedAppointments((ids) => [...ids, appointmentId]);
    notify('Your review has been submitted.');
  }

  if (loading) return <LoadingState />;

  return <div className="dashboard-page">
    <PageHeading eyebrow="Your patient portal" title={`Good ${greeting()}, ${profile?.firstName || 'there'}.`}
      description="Your health, your pace. Here’s what’s happening with your care."
      action={<button className="btn btn-quiet" type="button" onClick={refresh}><FiRefreshCw /> Refresh</button>} />
    {error && <Notice>{error}</Notice>}
    <section className="patient-welcome-card">
      <div className="welcome-card-copy"><span className="eyebrow eyebrow-light">Care that fits your life</span><h2>A good next step<br />starts <em>right here.</em></h2>
        <p>Find a thoughtful specialist and book time to talk about what matters to you.</p>
        <Link className="btn btn-light" to="/doctors">Find your doctor <FiArrowUpRight /></Link>
      </div>
      <div className="welcome-card-art"><span className="welcome-art-ring" /><FiHeart /><span className="welcome-art-star">✳</span><span className="welcome-art-label">A LITTLE MORE HUMAN.</span></div>
    </section>
    <div className="dashboard-stats patient-stats">
      <Stat icon={<FiCalendar />} label="Upcoming visits" value={upcoming.length} note="On your calendar" />
      <Stat icon={<FiClock />} label="Awaiting confirmation" value={appointments.filter((a) => a.status === 'PENDING').length} note="Your care team will be in touch" />
      <Stat icon={<FiHeart />} label="Past appointments" value={history.length} note="Your care journey" />
    </div>
    <section className="dashboard-panel">
      <div className="panel-heading"><div><span className="eyebrow">{showHistory ? 'Your care journey' : 'On the horizon'}</span><h2>{showHistory ? 'Appointment history' : 'Upcoming visits'}</h2></div>
        <button className="text-button" type="button" onClick={() => setShowHistory(!showHistory)}>{showHistory ? 'Upcoming visits' : 'View history'} <FiArrowUpRight /></button>
      </div>
      {showHistory ? history.length ? <AppointmentList appointments={history} reviewedAppointments={reviewedAppointments} onReviewSaved={reviewSaved} /> : <EmptyState title="Your story starts here">Past visits will be saved here.</EmptyState>
        : upcoming.length ? <AppointmentList appointments={upcoming} onCancel={cancel} cancelling={cancelling} allowReschedule />
          : <EmptyState title="Nothing on your calendar yet">A conversation with the right doctor can be a great first step.
            <Link to="/doctors" className="btn btn-outline">Find your doctor <FiArrowUpRight /></Link>
          </EmptyState>}
    </section>
    {waitlist.length > 0 && <section className="dashboard-panel"><div className="panel-heading"><div><span className="eyebrow">Appointment updates</span><h2>Your waitlists</h2></div></div>
      <div className="appointment-list">{waitlist.map((entry) => <article className="appointment-row" key={entry.id}>
        <div className="appointment-details"><span className="appointment-type">{entry.specialization}</span>
          <h3>Dr. {fullName({ firstName: entry.doctorFirstName, lastName: entry.doctorLastName })}</h3>
          <span className="appointment-meta">Looking for an appointment on {formatDate(entry.date)}</span>
        </div><button className="text-button danger-text" type="button" onClick={() => leaveWaitlist(entry)}>Leave waitlist</button>
      </article>)}</div>
    </section>}
    <section className="dashboard-panel profile-summary">
      <div className="panel-heading"><div><span className="eyebrow">Your details</span><h2>Patient profile</h2></div>
        {!editingProfile && <button className="btn btn-quiet" type="button" onClick={startProfileEdit}><FiEdit2 /> Edit profile</button>}
      </div>
      {profile && (editingProfile ? <form className="dashboard-form" onSubmit={saveProfile}>
        <div className="form-two-column">
          <div><label htmlFor="patient-first-name">First name</label><input id="patient-first-name" maxLength="80" required value={profileForm.firstName} onChange={(event) => setProfileForm({ ...profileForm, firstName: event.target.value })} /></div>
          <div><label htmlFor="patient-last-name">Last name</label><input id="patient-last-name" maxLength="80" required value={profileForm.lastName} onChange={(event) => setProfileForm({ ...profileForm, lastName: event.target.value })} /></div>
        </div>
        <label htmlFor="patient-email">Email address</label><input id="patient-email" type="email" value={profile.email} disabled />
        <div className="form-two-column">
          <div><label htmlFor="patient-date-of-birth">Date of birth</label><input id="patient-date-of-birth" type="date" max={localDateValue(new Date())} value={profileForm.dateOfBirth} onChange={(event) => setProfileForm({ ...profileForm, dateOfBirth: event.target.value })} /></div>
          <div><label htmlFor="patient-phone">Phone</label><input id="patient-phone" type="tel" maxLength="20" value={profileForm.phoneNumber} onChange={(event) => setProfileForm({ ...profileForm, phoneNumber: event.target.value })} /></div>
        </div>
        {error && <Notice>{error}</Notice>}
        <div className="form-actions"><button className="btn btn-primary" type="submit" disabled={savingProfile}>{savingProfile ? 'Saving…' : 'Save profile'}</button>
          <button className="btn btn-quiet" type="button" onClick={() => setEditingProfile(false)} disabled={savingProfile}>Cancel</button></div>
      </form> : <div className="profile-summary-grid">
        <ProfileField label="Name" value={fullName(profile)} /><ProfileField label="Email" value={profile.email} />
        <ProfileField label="Date of birth" value={formatDate(profile.dateOfBirth)} /><ProfileField label="Phone" value={profile.phoneNumber || 'Not provided'} />
      </div>)}
    </section>
    <div className="dashboard-callout"><FiHeart /><span><strong>Your care, all in one place.</strong> View your <Link to="/patient/records">medical records</Link> and <Link to="/patient/prescriptions">prescriptions</Link>.</span></div>
  </div>;
}

function AppointmentList({ appointments, onCancel, cancelling, allowReschedule = false, reviewedAppointments = [], onReviewSaved }) {
  const [historyId, setHistoryId] = useState(null);
  const [reschedules, setReschedules] = useState([]);
  const [historyLoading, setHistoryLoading] = useState(false);
  const [historyError, setHistoryError] = useState('');

  async function toggleRescheduleHistory(appointment) {
    if (historyId === appointment.id) {
      setHistoryId(null);
      return;
    }
    setHistoryId(appointment.id);
    setHistoryLoading(true);
    setHistoryError('');
    try {
      const { data } = await api.get(`/appointments/${appointment.id}/reschedule-history`);
      setReschedules(data);
    } catch (failure) {
      setHistoryError(getApiError(failure));
    } finally {
      setHistoryLoading(false);
    }
  }

  return <div className="appointment-list">{appointments.map((appointment) => (
    <article className="appointment-row" key={appointment.id}>
      <div className="appointment-date-block"><strong>{new Date(`${appointment.date}T12:00:00`).getDate()}</strong><span>{new Date(`${appointment.date}T12:00:00`).toLocaleDateString('en', { month: 'short' })}</span></div>
      <div className="appointment-details"><span className="appointment-type">{appointment.specialization}</span><h3>Dr. {fullName({ firstName: appointment.doctorFirstName, lastName: appointment.doctorLastName })}</h3>
        <span className="appointment-meta"><FiCalendar /> {formatDate(appointment.date)} <FiClock /> {formatTime(appointment.startTime)} – {formatTime(appointment.endTime)}</span>
        {appointment.reason && <span className="appointment-reason">{appointment.reason}</span>}
        {appointment.status === 'COMPLETED' && !reviewedAppointments.includes(appointment.id)
          && <PatientReviewForm appointment={appointment} onSaved={onReviewSaved} />}
      </div>
      <div className="appointment-row-actions"><StatusBadge status={appointment.status} />
        {['PENDING', 'CONFIRMED'].includes(appointment.status) && <AppointmentPaymentButton appointmentId={appointment.id} />}
        {appointment.status === 'CONFIRMED' && <VideoCallButton appointmentId={appointment.id} />}
        <button className="text-button" type="button" onClick={() => toggleRescheduleHistory(appointment)}>Reschedule history</button>
        {allowReschedule && canCancelAppointment(appointment) && <Link className="text-button" to={`/doctors/${appointment.doctorId}?reschedule=${appointment.id}`}>Reschedule visit</Link>}
        {onCancel && canCancelAppointment(appointment) && <button className="text-button danger-text" type="button" disabled={cancelling === appointment.id}
          onClick={() => onCancel(appointment)}>{cancelling === appointment.id ? 'Cancelling…' : 'Cancel visit'}</button>}
      </div>
      {historyId === appointment.id && <div className="appointment-reason">
        {historyLoading ? 'Loading reschedule history…' : historyError ? <Notice>{historyError}</Notice>
          : reschedules.length ? reschedules.map((item) => <p key={item.id}>
            {formatDate(item.previousDate)} {formatTime(item.previousStartTime)} → {formatDate(item.newDate)} {formatTime(item.newStartTime)}
          </p>) : 'This appointment has not been rescheduled.'}
      </div>}
    </article>
  ))}</div>;
}

function PatientReviewForm({ appointment, onSaved }) {
  const [rating, setRating] = useState('5');
  const [feedback, setFeedback] = useState('');
  const [error, setError] = useState('');
  const [saving, setSaving] = useState(false);

  async function submit(event) {
    event.preventDefault();
    setSaving(true);
    setError('');
    try {
      await api.post(`/appointments/${appointment.id}/review`, {
        rating: Number(rating),
        feedback: feedback.trim() || null,
      });
      onSaved(appointment.id);
    } catch (failure) {
      setError(getApiError(failure));
    } finally {
      setSaving(false);
    }
  }

  return <form className="dashboard-form" onSubmit={submit}>
    <label htmlFor={`review-rating-${appointment.id}`}>Rate your visit</label>
    <select id={`review-rating-${appointment.id}`} value={rating} onChange={(event) => setRating(event.target.value)}>
      {[5, 4, 3, 2, 1].map((value) => <option value={value} key={value}>{value} {value === 1 ? 'star' : 'stars'}</option>)}
    </select>
    <label htmlFor={`review-feedback-${appointment.id}`}>Feedback <span className="optional-label">Optional</span></label>
    <textarea id={`review-feedback-${appointment.id}`} maxLength="1000" rows="2" value={feedback}
      onChange={(event) => setFeedback(event.target.value)} />
    {error && <Notice>{error}</Notice>}
    <button className="btn btn-quiet" type="submit" disabled={saving}>{saving ? 'Submitting…' : 'Submit review'}</button>
  </form>;
}

function Stat({ icon, label, value, note }) {
  return <article className="stat-card"><span className="stat-icon">{icon}</span><span className="stat-label">{label}</span><strong>{value}</strong><span className="stat-note">{note}</span></article>;
}

function ProfileField({ label, value }) {
  return <div className="profile-field"><span>{label}</span><strong>{value}</strong></div>;
}

function greeting() {
  const hour = new Date().getHours();
  return hour < 12 ? 'morning' : hour < 18 ? 'afternoon' : 'evening';
}
