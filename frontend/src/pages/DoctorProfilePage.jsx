import { useEffect, useState } from 'react';
import { Link, useNavigate, useParams, useSearchParams } from 'react-router-dom';
import { FiArrowLeft, FiArrowUpRight, FiCalendar, FiClock, FiHeart, FiMapPin } from 'react-icons/fi';
import { api, getApiError } from '../api/client.js';
import { useAuth } from '../context/AuthContext.jsx';
import { useToast } from '../context/ToastContext.jsx';
import { formatDate, formatTime, fullName, localDateValue } from '../utils/format.js';
import LoadingState from '../components/LoadingState.jsx';
import Notice from '../components/Notice.jsx';

function minimumDate() {
  const date = new Date();
  date.setDate(date.getDate() + 1);
  return localDateValue(date);
}

export default function DoctorProfilePage() {
  const { doctorId } = useParams();
  const [searchParams] = useSearchParams();
  const rescheduleId = searchParams.get('reschedule');
  const { user } = useAuth();
  const navigate = useNavigate();
  const { notify } = useToast();
  const [doctor, setDoctor] = useState(null);
  const [reviewSummary, setReviewSummary] = useState(null);
  const [reviewError, setReviewError] = useState('');
  const [date, setDate] = useState(() => searchParams.get('date') || minimumDate());
  const [slots, setSlots] = useState([]);
  const [selectedSlot, setSelectedSlot] = useState('');
  const [reason, setReason] = useState('');
  const [loading, setLoading] = useState(true);
  const [slotsLoading, setSlotsLoading] = useState(false);
  const [error, setError] = useState('');
  const [booking, setBooking] = useState(false);
  const [waitlistJoined, setWaitlistJoined] = useState(false);

  useEffect(() => {
    let active = true;
    setReviewSummary(null);
    setReviewError('');
    api.get(`/doctors/${doctorId}`)
      .then(({ data }) => { if (active) setDoctor(data); })
      .catch((failure) => { if (active) setError(getApiError(failure)); })
      .finally(() => { if (active) setLoading(false); });
    api.get(`/doctors/${doctorId}/reviews`)
      .then(({ data }) => { if (active) setReviewSummary(data); })
      .catch((failure) => { if (active) setReviewError(getApiError(failure)); });
    return () => { active = false; };
  }, [doctorId]);

  useEffect(() => {
    let active = true;
    setSlotsLoading(true);
    setError('');
    setSelectedSlot('');
    api.get(`/doctors/${doctorId}/availability`, { params: { date } })
      .then(({ data }) => { if (active) setSlots(data); })
      .catch((failure) => { if (active) setError(getApiError(failure)); })
      .finally(() => { if (active) setSlotsLoading(false); });
    return () => { active = false; };
  }, [doctorId, date]);

  async function bookAppointment(event) {
    event.preventDefault();
    if (!user) {
      navigate('/login', { state: { from: `/doctors/${doctorId}` } });
      return;
    }
    if (user.role !== 'PATIENT') {
      notify('Only patient accounts can book appointments.', 'error');
      return;
    }
    if (!selectedSlot) return;
    setBooking(true);
    setError('');
    try {
      if (rescheduleId) {
        await api.put(`/appointments/${rescheduleId}/reschedule`, { availabilityId: Number(selectedSlot) });
        notify('Your appointment time has been updated. The doctor will confirm the new time.');
        navigate('/patient/dashboard', { replace: true });
        return;
      }
      await api.post('/appointments', { availabilityId: Number(selectedSlot), reason: reason.trim() || null });
      notify('Your appointment request is booked. Your doctor will confirm it shortly.');
      setSelectedSlot('');
      setReason('');
      const { data } = await api.get(`/doctors/${doctorId}/availability`, { params: { date } });
      setSlots(data);
    } catch (failure) {
      setError(getApiError(failure));
    } finally {
      setBooking(false);
    }
  }

  async function joinWaitlist() {
    if (!user) {
      navigate('/login', { state: { from: `/doctors/${doctorId}?date=${date}` } });
      return;
    }
    if (user.role !== 'PATIENT') {
      notify('Only patient accounts can join an appointment waitlist.', 'error');
      return;
    }
    setBooking(true);
    setError('');
    try {
      await api.post('/patients/me/waitlist', { doctorId: Number(doctorId), date });
      setWaitlistJoined(true);
      notify('You have joined the waitlist for this date.');
    } catch (failure) {
      setError(getApiError(failure));
    } finally {
      setBooking(false);
    }
  }

  if (loading) return <div className="section-wrap profile-loading"><LoadingState label="Opening doctor profile…" /></div>;
  if (!doctor) return <div className="section-wrap profile-loading"><Notice>{error || 'Doctor not found.'}</Notice><Link to="/doctors" className="text-link"><FiArrowLeft /> Back to doctors</Link></div>;
  const initials = `${doctor.firstName?.[0] || ''}${doctor.lastName?.[0] || ''}`;

  return (
    <div className="doctor-profile-page">
      <div className="section-wrap profile-back"><Link to="/doctors" className="text-link"><FiArrowLeft /> Back to our doctors</Link></div>
      <section className="section-wrap profile-layout">
        <div className="profile-main">
          <div className="profile-portrait">
            <div className="profile-portrait-disc"><span>{initials}</span></div>
            <span className="portrait-label">HERE FOR YOUR HEALTH</span>
            <span className="portrait-spark portrait-spark-one" /><span className="portrait-spark portrait-spark-two" />
          </div>
          <div className="profile-copy">
            <span className="eyebrow">{doctor.specialization}</span>
            <h1>Dr. {fullName(doctor)}</h1>
            <p className="profile-license">Licensed physician · {doctor.licenseNumber}{doctor.yearsExperience == null ? '' : ` · ${doctor.yearsExperience} years of experience`}</p>
            <p className="profile-bio">{doctor.bio || `Dr. ${fullName(doctor)} is part of the Northstar ${doctor.specialization} care team, where thoughtful listening and personal care come first.`}</p>
            {reviewError && <Notice>{reviewError}</Notice>}
            {reviewSummary && <section className="doctor-review-summary" aria-label="Patient reviews">
              <strong>{reviewSummary.reviewCount ? `${reviewSummary.averageRating.toFixed(1)} / 5` : 'No ratings yet'}</strong>
              <span>{reviewSummary.reviewCount} verified appointment {reviewSummary.reviewCount === 1 ? 'review' : 'reviews'}</span>
              {reviewSummary.reviews.slice(0, 3).map((review) => <blockquote key={review.id}>
                <span aria-label={`${review.rating} out of 5 stars`}>{'★'.repeat(review.rating)}</span>
                {review.feedback && <p>{review.feedback}</p>}
              </blockquote>)}
            </section>}
            <div className="profile-facts"><span><FiMapPin /> Northstar Health</span><span><FiHeart /> Care that listens</span></div>
            <a href="#book-visit" className="btn btn-primary btn-large">See available visits <FiArrowUpRight /></a>
          </div>
        </div>
        <aside className="booking-card" id="book-visit">
          <div className="booking-card-heading"><span className="eyebrow">{rescheduleId ? 'Update your visit' : 'Take the next step'}</span><h2>{rescheduleId ? <>Choose a new<br />visit time.</> : <>Find a time<br />that works.</>}</h2><p>{rescheduleId ? 'Select another open time with this doctor. The updated appointment will need confirmation.' : 'Choose an open visit time. Your appointment will be requested as pending.'}</p></div>
          <form onSubmit={bookAppointment} className="booking-form">
            <label htmlFor="visit-date">Choose a date</label>
            <div className="input-with-icon"><FiCalendar /><input id="visit-date" type="date" min={minimumDate()} value={date}
              onChange={(event) => { setDate(event.target.value); setWaitlistJoined(false); }} required /></div>
            {slotsLoading ? <LoadingState label="Checking open times…" compact /> : slots.length ? (
              <fieldset className="slot-picker"><legend>Available times</legend><div className="slot-grid">
                {slots.map((slot) => <label key={slot.id} className="slot-option">
                  <input type="radio" name="availability" value={slot.id} checked={selectedSlot === String(slot.id)}
                    onChange={() => setSelectedSlot(String(slot.id))} />
                  <span><FiClock /> {formatTime(slot.startTime)}</span>
                </label>)}
              </div></fieldset>
            ) : <div className="slot-empty"><p>No open visits on this date. Try another day.</p>
              {user?.role === 'PATIENT' && !rescheduleId && <button className="btn btn-outline" type="button" onClick={joinWaitlist} disabled={booking || waitlistJoined}>
                {waitlistJoined ? 'Joined waitlist' : 'Join this date’s waitlist'}
              </button>}
            </div>}
            <label htmlFor="visit-reason">What brings you in? <span className="optional-label">Optional</span></label>
            <textarea id="visit-reason" rows="3" maxLength="1000" placeholder="A short note for your care team"
              value={reason} onChange={(event) => setReason(event.target.value)} />
            {error && <Notice>{error}</Notice>}
            <button type="submit" className="btn btn-primary btn-full" disabled={!selectedSlot || booking || (user && user.role !== 'PATIENT')}>
              {booking ? (rescheduleId ? 'Updating visit…' : 'Requesting visit…') : user?.role === 'PATIENT' ? (rescheduleId ? 'Confirm new visit time' : 'Request this visit') : user ? 'Patient accounts only' : 'Sign in to book'} <FiArrowUpRight />
            </button>
            {user && user.role !== 'PATIENT' && <span className="form-note">Patient accounts can request visits.</span>}
            {!user && <span className="form-note">New to Northstar? <Link to="/register">Create a patient account</Link></span>}
            {slots.length > 0 && <span className="form-note">Available on {formatDate(date)} · Times shown in clinic local time</span>}
          </form>
        </aside>
      </section>
    </div>
  );
}
