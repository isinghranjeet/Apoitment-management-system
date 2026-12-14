import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import { FiArrowUpRight, FiCalendar, FiCheck, FiClock, FiFileText, FiRefreshCw, FiUser, FiX } from 'react-icons/fi';
import { api, getApiError } from '../api/client.js';
import { useAuth } from '../context/AuthContext.jsx';
import { useToast } from '../context/ToastContext.jsx';
import { formatDate, formatTime, fullName, localDateValue } from '../utils/format.js';
import { downloadFile } from '../utils/download.js';
import EmptyState from '../components/EmptyState.jsx';
import LoadingState from '../components/LoadingState.jsx';
import Notice from '../components/Notice.jsx';
import PageHeading from '../components/PageHeading.jsx';
import StatusBadge from '../components/StatusBadge.jsx';
import VideoCallButton from '../components/VideoCallButton.jsx';

export default function DoctorDashboard() {
  const { user } = useAuth();
  const { notify } = useToast();
  const [appointments, setAppointments] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [savingId, setSavingId] = useState(null);
  const [showHistory, setShowHistory] = useState(false);

  const refresh = useCallback(async () => {
    setError('');
    try {
      const { data } = await api.get('/appointments/doctor');
      setAppointments(data);
    } catch (failure) {
      setError(getApiError(failure));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => { refresh(); }, [refresh]);

  const now = new Date();
  const upcoming = useMemo(() => appointments.filter((item) =>
    ['PENDING', 'CONFIRMED'].includes(item.status) && new Date(`${item.date}T${item.startTime}`) >= now),
  [appointments]);
  const history = useMemo(() => appointments.filter((item) =>
    !['PENDING', 'CONFIRMED'].includes(item.status) || new Date(`${item.date}T${item.startTime}`) < now),
  [appointments]);
  const pending = appointments.filter((item) => item.status === 'PENDING');
  const todayCount = appointments.filter((item) => item.date === localDateValue(new Date())).length;

  async function decide(appointment, status) {
    setSavingId(appointment.id);
    setError('');
    try {
      await api.patch(`/appointments/${appointment.id}/decision`, null, { params: { status } });
      notify(`Appointment ${status.toLowerCase()}.`);
      await refresh();
    } catch (failure) {
      setError(getApiError(failure));
    } finally {
      setSavingId(null);
    }
  }

  if (loading) return <LoadingState label="Loading your appointments…" />;

  return <div className="dashboard-page">
    <PageHeading eyebrow="Your doctor workspace" title={`Good ${greeting()}, Dr. ${user?.lastName || ''}.`}
      description="Your patients and upcoming care, all in one place."
      action={<button className="btn btn-quiet" type="button" onClick={refresh}><FiRefreshCw /> Refresh</button>} />
    {error && <Notice>{error}</Notice>}
    <div className="dashboard-stats">
      <Stat icon={<FiCalendar />} label="Today's visits" value={todayCount} note="Scheduled for today" />
      <Stat icon={<FiCalendar />} label="Upcoming visits" value={upcoming.length} note="Scheduled with your patients" />
      <Stat icon={<FiClock />} label="Needs your attention" value={pending.length} note="Pending appointment requests" />
      <Stat icon={<FiCheck />} label="Completed visits" value={appointments.filter((item) => item.status === 'COMPLETED').length} note="Your patient care history" />
    </div>
    <section className="dashboard-panel">
      <div className="panel-heading"><div><span className="eyebrow">{showHistory ? 'Your care journey' : 'Your patient schedule'}</span><h2>{showHistory ? 'Appointment history' : 'Upcoming appointments'}</h2></div>
        <button className="text-button" type="button" onClick={() => setShowHistory(!showHistory)}>{showHistory ? 'Upcoming visits' : 'View history'} <FiArrowUpRight /></button>
      </div>
      {showHistory ? <AppointmentTable appointments={history} onDecide={decide} savingId={savingId} />
        : upcoming.length ? <AppointmentTable appointments={upcoming} onDecide={decide} savingId={savingId} />
          : <EmptyState title="A little room to breathe">New appointment requests from your patients will appear here.
            <Link to="/doctor/availability" className="btn btn-outline">Manage availability <FiArrowUpRight /></Link>
          </EmptyState>}
    </section>
  </div>;
}

export function DoctorAvailabilityPage() {
  const { user } = useAuth();
  const { notify } = useToast();
  const [date, setDate] = useState(defaultAvailabilityDate);
  const [slots, setSlots] = useState([]);
  const [appointments, setAppointments] = useState([]);
  const [form, setForm] = useState({ startTime: '09:00', endTime: '09:30' });
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [deletingId, setDeletingId] = useState(null);
  const [error, setError] = useState('');

  const refresh = useCallback(async () => {
    setError('');
    try {
      const [slotResponse, appointmentResponse] = await Promise.all([
        api.get(`/doctors/${user.id}/availability`, { params: { date } }),
        api.get('/appointments/doctor'),
      ]);
      setSlots(slotResponse.data);
      setAppointments(appointmentResponse.data);
    } catch (failure) {
      setError(getApiError(failure));
    } finally {
      setLoading(false);
    }
  }, [date, user.id]);

  useEffect(() => { refresh(); }, [refresh]);

  async function addSlot(event) {
    event.preventDefault();
    setSaving(true);
    setError('');
    try {
      await api.post('/doctor/availability', { date, startTime: form.startTime, endTime: form.endTime });
      notify('Availability added.');
      await refresh();
    } catch (failure) {
      setError(getApiError(failure));
    } finally {
      setSaving(false);
    }
  }

  async function removeSlot(slot) {
    if (!window.confirm(`Remove the ${formatTime(slot.startTime)} appointment window?`)) return;
    setDeletingId(slot.id);
    setError('');
    try {
      await api.delete(`/doctor/availability/${slot.id}`);
      notify('Availability removed.');
      await refresh();
    } catch (failure) {
      setError(getApiError(failure));
    } finally {
      setDeletingId(null);
    }
  }

  const dayAppointments = appointments.filter((item) => item.date === date)
    .sort((a, b) => a.startTime.localeCompare(b.startTime));
  const hasAppointmentHistory = (slot) => dayAppointments.some((item) =>
    item.startTime === slot.startTime && item.endTime === slot.endTime);

  return <div className="dashboard-page">
    <PageHeading eyebrow="Shape your schedule" title="Your availability"
      description="Add appointment windows for patients to request. Open windows appear in your schedule below." />
    {error && <Notice>{error}</Notice>}
    <div className="availability-layout">
      <section className="dashboard-panel availability-create">
        <div className="panel-heading"><div><span className="eyebrow">Make room for care</span><h2>Add a time window</h2></div><span className="panel-icon"><FiCalendar /></span></div>
        <form className="dashboard-form" onSubmit={addSlot}>
          <label htmlFor="availability-date">Date</label><input id="availability-date" type="date" min={defaultAvailabilityDate()} value={date}
            onChange={(event) => setDate(event.target.value)} required />
          <div className="form-two-column">
            <div><label htmlFor="start-time">Starts</label><input id="start-time" type="time" value={form.startTime}
              onChange={(event) => setForm({ ...form, startTime: event.target.value })} required /></div>
            <div><label htmlFor="end-time">Ends</label><input id="end-time" type="time" value={form.endTime}
              onChange={(event) => setForm({ ...form, endTime: event.target.value })} required /></div>
          </div>
          <span className="field-hint">The end time must be after the start time.</span>
          <button type="submit" className="btn btn-primary btn-full" disabled={saving}>{saving ? 'Adding time…' : 'Add availability'} <FiArrowUpRight /></button>
        </form>
      </section>
      <section className="dashboard-panel availability-list-panel">
        <div className="panel-heading"><div><span className="eyebrow">{formatDate(date)}</span><h2>Your schedule</h2></div>
          <input className="schedule-date-input" aria-label="View a date" type="date" min={defaultAvailabilityDate()} value={date} onChange={(event) => setDate(event.target.value)} /></div>
        {loading ? <LoadingState compact label="Checking your schedule…" /> : slots.length || dayAppointments.length ? (
          <div className="schedule-list">
            {slots.map((slot) => <div className="schedule-slot" key={slot.id}><span className="schedule-slot-time">{formatTime(slot.startTime)}<small>{formatTime(slot.endTime)}</small></span><span className="schedule-slot-status"><span className="schedule-dot" /> Open for booking</span>
              {hasAppointmentHistory(slot) ? <span className="table-no-action">History retained</span> : <button type="button" className="icon-action danger-action" aria-label={`Remove open time at ${formatTime(slot.startTime)}`} disabled={deletingId === slot.id} onClick={() => removeSlot(slot)}><FiX /></button>}</div>)}
            {dayAppointments.map((item) => <div className="schedule-slot schedule-slot-booked" key={item.id}><span className="schedule-slot-time">{formatTime(item.startTime)}<small>{formatTime(item.endTime)}</small></span><span className="schedule-slot-status"><FiUser /> {fullName({ firstName: item.patientFirstName, lastName: item.patientLastName })}</span><StatusBadge status={item.status} /></div>)}
            {!slots.length && !dayAppointments.length && <EmptyState title="No open windows">Add an appointment window to make it available to patients.</EmptyState>}
          </div>
        ) : <EmptyState title="A clear calendar">No availability or appointments on this date.</EmptyState>}
        <p className="form-note availability-note">Booked windows are not listed as open slots. Appointment history is shown here for this date.</p>
      </section>
    </div>
    <div className="dashboard-callout"><FiClock /><span><strong>Need to update a booked visit?</strong> Manage appointment requests from your <Link to="/doctor/dashboard">appointment dashboard</Link>.</span></div>
  </div>;
}

function AppointmentTable({ appointments, onDecide, savingId }) {
  const { notify } = useToast();
  const [recordAppointment, setRecordAppointment] = useState(null);
  const [recordId, setRecordId] = useState(null);
  const [medicalRecord, setMedicalRecord] = useState({ diagnosis: '', consultationNotes: '', treatmentPlan: '', followUpRecommendations: '' });
  const [prescription, setPrescription] = useState({ medicineName: '', dosage: '', frequency: '', duration: '', instructions: '' });
  const [patientReports, setPatientReports] = useState([]);
  const [downloadingReportId, setDownloadingReportId] = useState(null);
  const [recordError, setRecordError] = useState('');
  const [recordSaving, setRecordSaving] = useState(false);

  async function openRecord(appointment) {
    setRecordAppointment(appointment);
    setRecordId(null);
    setRecordError('');
    try {
      const [recordResponse, reportResponse] = await Promise.all([
        api.get(`/doctor/patients/${appointment.patientId}/medical-records`),
        api.get(`/doctor/patients/${appointment.patientId}/reports`),
      ]);
      setPatientReports(reportResponse.data);
      const existing = recordResponse.data.find((item) => item.appointmentId === appointment.id);
      if (existing) setRecordId(existing.id);
      else setMedicalRecord({ diagnosis: '', consultationNotes: '', treatmentPlan: '', followUpRecommendations: '' });
    } catch (failure) {
      setRecordError(getApiError(failure));
    }
  }

  async function downloadPatientReport(report) {
    setDownloadingReportId(report.id);
    setRecordError('');
    try {
      await downloadFile(`/doctor/reports/${report.id}/file`, report.fileName);
    } catch (failure) {
      setRecordError(getApiError(failure));
    } finally {
      setDownloadingReportId(null);
    }
  }

  async function saveRecord(event) {
    event.preventDefault();
    setRecordSaving(true);
    setRecordError('');
    try {
      const { data } = await api.post(`/doctor/appointments/${recordAppointment.id}/medical-record`, medicalRecord);
      setRecordId(data.id);
      notify('Medical record saved.');
    } catch (failure) {
      setRecordError(getApiError(failure));
    } finally {
      setRecordSaving(false);
    }
  }

  async function savePrescription(event) {
    event.preventDefault();
    setRecordSaving(true);
    setRecordError('');
    try {
      await api.post(`/doctor/medical-records/${recordId}/prescriptions`, prescription);
      notify('Prescription added to the patient record.');
      setPrescription({ medicineName: '', dosage: '', frequency: '', duration: '', instructions: '' });
      setRecordAppointment(null);
    } catch (failure) {
      setRecordError(getApiError(failure));
    } finally {
      setRecordSaving(false);
    }
  }

  if (!appointments.length) return <EmptyState title="No appointments to show">Your appointment history will appear here.</EmptyState>;
  return <div className="table-scroll"><table className="data-table"><thead><tr><th>Patient</th><th>Visit</th><th>Date & time</th><th>Status</th><th>Actions</th></tr></thead>
    <tbody>{appointments.map((appointment) => {
      const canComplete = appointment.status === 'CONFIRMED'
        && new Date(`${appointment.date}T${appointment.endTime}`) <= new Date();
      return <tr key={appointment.id}>
        <td><div className="table-person"><span className="table-avatar">{appointment.patientFirstName?.[0]}{appointment.patientLastName?.[0]}</span><span><strong>{fullName({ firstName: appointment.patientFirstName, lastName: appointment.patientLastName })}</strong><small>{appointment.patientEmail}</small></span></div></td>
        <td><span className="table-main">{appointment.specialization}</span>{appointment.reason && <small className="table-sub">{appointment.reason}</small>}</td>
        <td><span className="table-main">{formatDate(appointment.date)}</span><small className="table-sub">{formatTime(appointment.startTime)} – {formatTime(appointment.endTime)}</small></td>
        <td><StatusBadge status={appointment.status} /></td>
        <td><div className="table-actions">
          {appointment.status === 'PENDING' && <>
            <button type="button" className="icon-action confirm-action" title="Confirm" aria-label={`Confirm ${appointment.patientFirstName}'s visit`} disabled={savingId === appointment.id} onClick={() => onDecide(appointment, 'CONFIRMED')}><FiCheck /></button>
            <button type="button" className="icon-action danger-action" title="Reject" aria-label={`Reject ${appointment.patientFirstName}'s visit`} disabled={savingId === appointment.id} onClick={() => onDecide(appointment, 'REJECTED')}><FiX /></button>
          </>}
          {canComplete && <button type="button" className="text-button" disabled={savingId === appointment.id} onClick={() => onDecide(appointment, 'COMPLETED')}>Complete</button>}
          {appointment.status === 'CONFIRMED' && <VideoCallButton appointmentId={appointment.id} />}
          {['CONFIRMED', 'COMPLETED'].includes(appointment.status) && <button type="button" className="text-button" onClick={() => openRecord(appointment)}><FiFileText /> Clinical record</button>}
          {!['PENDING', 'CONFIRMED'].includes(appointment.status) && <span className="table-no-action">Visit recorded</span>}
          {appointment.status === 'CONFIRMED' && !canComplete && <span className="table-no-action">Confirmed</span>}
        </div></td>
      </tr>
    })}</tbody></table>
    {recordAppointment && <section className="dashboard-panel medical-record-editor">
      <div className="panel-heading"><div><span className="eyebrow">Patient: {fullName({ firstName: recordAppointment.patientFirstName, lastName: recordAppointment.patientLastName })}</span><h2>{recordId ? 'Add prescription' : 'Clinical note'}</h2></div>
        <button type="button" className="text-button" onClick={() => setRecordAppointment(null)}>Close</button></div>
      {recordError && <Notice>{recordError}</Notice>}
      <section className="dashboard-panel"><div className="panel-heading"><div><span className="eyebrow">Patient documents</span><h2>Medical reports</h2></div></div>
        {patientReports.length ? <div className="appointment-list">{patientReports.map((report) => <article className="appointment-row" key={report.id}>
          <div className="appointment-details"><h3>{report.fileName}</h3><span className="appointment-meta">{report.description || report.contentType}</span></div>
          <button type="button" className="text-button" disabled={downloadingReportId === report.id} onClick={() => downloadPatientReport(report)}>
            {downloadingReportId === report.id ? 'Downloading…' : 'Download report'}
          </button>
        </article>)}</div> : <p className="form-note">The patient has not uploaded any reports.</p>}
      </section>
      {!recordId ? <form className="dashboard-form" onSubmit={saveRecord}>
        <label htmlFor="record-diagnosis">Diagnosis</label><input id="record-diagnosis" maxLength="2000" value={medicalRecord.diagnosis} onChange={(event) => setMedicalRecord({ ...medicalRecord, diagnosis: event.target.value })} required />
        <label htmlFor="record-notes">Consultation notes</label><textarea id="record-notes" maxLength="10000" value={medicalRecord.consultationNotes} onChange={(event) => setMedicalRecord({ ...medicalRecord, consultationNotes: event.target.value })} required />
        <label htmlFor="record-plan">Treatment plan</label><textarea id="record-plan" maxLength="5000" value={medicalRecord.treatmentPlan} onChange={(event) => setMedicalRecord({ ...medicalRecord, treatmentPlan: event.target.value })} />
        <label htmlFor="record-followup">Follow-up recommendations</label><textarea id="record-followup" maxLength="2000" value={medicalRecord.followUpRecommendations} onChange={(event) => setMedicalRecord({ ...medicalRecord, followUpRecommendations: event.target.value })} />
        <button className="btn btn-primary" type="submit" disabled={recordSaving}>{recordSaving ? 'Saving…' : 'Save clinical note'}</button>
      </form> : <form className="dashboard-form" onSubmit={savePrescription}>
        <label htmlFor="prescription-medicine">Medicine</label><input id="prescription-medicine" maxLength="160" value={prescription.medicineName} onChange={(event) => setPrescription({ ...prescription, medicineName: event.target.value })} required />
        <label htmlFor="prescription-dosage">Dosage</label><input id="prescription-dosage" maxLength="120" value={prescription.dosage} onChange={(event) => setPrescription({ ...prescription, dosage: event.target.value })} required />
        <div className="form-two-column">
          <div><label htmlFor="prescription-frequency">Frequency</label><input id="prescription-frequency" maxLength="120" value={prescription.frequency} onChange={(event) => setPrescription({ ...prescription, frequency: event.target.value })} required /></div>
          <div><label htmlFor="prescription-duration">Duration</label><input id="prescription-duration" maxLength="120" value={prescription.duration} onChange={(event) => setPrescription({ ...prescription, duration: event.target.value })} required /></div>
        </div>
        <label htmlFor="prescription-instructions">Instructions</label><textarea id="prescription-instructions" maxLength="2000" value={prescription.instructions} onChange={(event) => setPrescription({ ...prescription, instructions: event.target.value })} />
        <button className="btn btn-primary" type="submit" disabled={recordSaving}>{recordSaving ? 'Saving…' : 'Save prescription'}</button>
      </form>}
    </section>}</div>;
}

function Stat({ icon, label, value, note }) {
  return <article className="stat-card"><span className="stat-icon">{icon}</span><span className="stat-label">{label}</span><strong>{value}</strong><span className="stat-note">{note}</span></article>;
}

function greeting() {
  const hour = new Date().getHours();
  return hour < 12 ? 'morning' : hour < 18 ? 'afternoon' : 'evening';
}

function defaultAvailabilityDate() {
  const date = new Date();
  date.setDate(date.getDate() + 1);
  return localDateValue(date);
}
