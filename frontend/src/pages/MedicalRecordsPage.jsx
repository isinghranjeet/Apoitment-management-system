import { useEffect, useRef, useState } from 'react';
import { FiBell, FiDownload, FiFileText, FiHeart, FiPrinter, FiUpload } from 'react-icons/fi';
import { api, getApiError } from '../api/client.js';
import EmptyState from '../components/EmptyState.jsx';
import LoadingState from '../components/LoadingState.jsx';
import Notice from '../components/Notice.jsx';
import PageHeading from '../components/PageHeading.jsx';
import { formatDate, formatTime, localDateValue } from '../utils/format.js';
import { downloadFile } from '../utils/download.js';
import { useToast } from '../context/ToastContext.jsx';

export default function MedicalRecordsPage({ prescriptionsOnly = false }) {
  const [records, setRecords] = useState([]);
  const [reports, setReports] = useState([]);
  const [reminders, setReminders] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [reportError, setReportError] = useState('');
  const [reminderError, setReminderError] = useState('');
  const [selectedFile, setSelectedFile] = useState(null);
  const [description, setDescription] = useState('');
  const [uploading, setUploading] = useState(false);
  const [downloadingId, setDownloadingId] = useState(null);
  const [selectedReminderPrescription, setSelectedReminderPrescription] = useState(null);
  const [reminderDraft, setReminderDraft] = useState({ reminderTime: '09:00', startDate: '', endDate: '' });
  const [savingReminder, setSavingReminder] = useState(false);
  const fileInputRef = useRef(null);
  const { notify } = useToast();

  useEffect(() => {
    let active = true;
    const endpoint = prescriptionsOnly ? '/patients/me/prescriptions' : '/patients/me/medical-records';
    api.get(endpoint)
      .then(({ data }) => { if (active) setRecords(data); })
      .catch((failure) => { if (active) setError(getApiError(failure)); })
      .finally(() => { if (active) setLoading(false); });
    if (!prescriptionsOnly) {
      api.get('/patients/me/reports')
        .then(({ data }) => { if (active) setReports(data); })
        .catch((failure) => { if (active) setReportError(getApiError(failure)); });
    } else {
      api.get('/patients/me/medication-reminders')
        .then(({ data }) => { if (active) setReminders(data); })
        .catch((failure) => { if (active) setReminderError(getApiError(failure)); });
    }
    return () => { active = false; };
  }, [prescriptionsOnly]);

  async function uploadReport(event) {
    event.preventDefault();
    if (!selectedFile) return;
    if (selectedFile.size > 10 * 1024 * 1024) {
      setReportError('Medical report files must be 10 MB or smaller.');
      return;
    }
    const formData = new FormData();
    formData.append('file', selectedFile);
    if (description.trim()) formData.append('description', description.trim());
    setUploading(true);
    setReportError('');
    try {
      const { data } = await api.post('/patients/me/reports', formData, {
        headers: { 'Content-Type': 'multipart/form-data' },
      });
      setReports((items) => [data, ...items]);
      setSelectedFile(null);
      setDescription('');
      if (fileInputRef.current) fileInputRef.current.value = '';
      notify('Medical report uploaded securely.');
    } catch (failure) {
      setReportError(getApiError(failure));
    } finally {
      setUploading(false);
    }
  }

  async function downloadReport(report) {
    setDownloadingId(report.id);
    setReportError('');
    try {
      await downloadFile(`/patients/me/reports/${report.id}/file`, report.fileName);
    } catch (failure) {
      setReportError(getApiError(failure));
    } finally {
      setDownloadingId(null);
    }
  }

  function openReminderForm(prescriptionId) {
    const today = localDateValue(new Date());
    setReminderDraft({ reminderTime: '09:00', startDate: today, endDate: today });
    setReminderError('');
    setSelectedReminderPrescription(prescriptionId);
  }

  async function saveReminder(event, prescriptionId) {
    event.preventDefault();
    setSavingReminder(true);
    setReminderError('');
    try {
      const { data } = await api.post(
        `/patients/me/medication-reminders/prescriptions/${prescriptionId}`, reminderDraft);
      setReminders((items) => [...items, data].sort((a, b) => a.reminderTime.localeCompare(b.reminderTime)));
      setSelectedReminderPrescription(null);
      notify('Daily medication reminder scheduled.');
    } catch (failure) {
      setReminderError(getApiError(failure));
    } finally {
      setSavingReminder(false);
    }
  }

  async function deleteReminder(reminderId) {
    setReminderError('');
    try {
      await api.delete(`/patients/me/medication-reminders/${reminderId}`);
      setReminders((items) => items.filter((reminder) => reminder.id !== reminderId));
      notify('Medication reminder removed.');
    } catch (failure) {
      setReminderError(getApiError(failure));
    }
  }

  return <div className="dashboard-page">
    <PageHeading eyebrow="Your care, in one place"
      title={prescriptionsOnly ? 'Prescriptions' : 'Medical records'}
      description={prescriptionsOnly
        ? 'Review medicines prescribed by your care team.'
        : 'Visit notes and care plans shared by your doctors.'}
      action={prescriptionsOnly && records.length > 0
        ? <button type="button" className="btn btn-outline prescription-print-button" onClick={() => window.print()}>
          <FiPrinter /> Print prescriptions
        </button>
        : null} />
    {error && <Notice>{error}</Notice>}
    {prescriptionsOnly && reminderError && <Notice>{reminderError}</Notice>}
    {!prescriptionsOnly && <section className="dashboard-panel medical-report-panel">
      <div className="panel-heading"><div><span className="eyebrow">Your documents</span><h2>Medical reports</h2></div><span className="panel-icon"><FiFileText /></span></div>
      {reportError && <Notice>{reportError}</Notice>}
      <form className="dashboard-form" onSubmit={uploadReport}>
        <label htmlFor="medical-report-file">Upload a report (PDF, PNG, or JPEG; max 10 MB)</label>
        <input ref={fileInputRef} id="medical-report-file" type="file" accept=".pdf,.png,.jpg,.jpeg,application/pdf,image/png,image/jpeg"
          onChange={(event) => setSelectedFile(event.target.files?.[0] || null)} required />
        <label htmlFor="medical-report-description">Description <span className="optional-label">Optional</span></label>
        <input id="medical-report-description" maxLength="500" value={description}
          onChange={(event) => setDescription(event.target.value)} />
        <button type="submit" className="btn btn-primary" disabled={uploading || !selectedFile}>
          <FiUpload /> {uploading ? 'Uploading…' : 'Upload report'}
        </button>
      </form>
      {reports.length ? <div className="appointment-list">{reports.map((report) => <article className="appointment-row" key={report.id}>
        <div className="appointment-details"><span className="appointment-type">{formatDate(report.createdAt?.slice(0, 10))}</span>
          <h3>{report.fileName}</h3><span className="appointment-meta">{report.description || report.contentType} · {(report.fileSize / 1024).toFixed(0)} KB</span>
        </div><button className="text-button" type="button" disabled={downloadingId === report.id} onClick={() => downloadReport(report)}>
          <FiDownload /> {downloadingId === report.id ? 'Downloading…' : 'Download'}
        </button>
      </article>)}</div> : <p className="form-note">Your uploaded reports will appear here and can be shared with a Doctor who has treated you.</p>}
    </section>}
    {loading ? <LoadingState /> : records.length ? (
      <div className="medical-record-grid">
        {records.map((item) => prescriptionsOnly
          ? <article className="dashboard-panel medical-record-card" key={item.id}>
            <div className="panel-heading"><div><span className="eyebrow">{formatDate(item.createdAt)}</span><h2>{item.medicineName}</h2></div><span className="panel-icon"><FiHeart /></span></div>
            <dl className="medical-record-fields">
              <Field label="Diagnosis" value={item.diagnosis} />
              <Field label="Dosage" value={item.dosage} />
              <Field label="Frequency" value={item.frequency} />
              <Field label="Duration" value={item.duration} />
              {item.instructions && <Field label="Instructions" value={item.instructions} />}
            </dl>
            <div className="medication-reminders">
              {reminders.filter((reminder) => reminder.prescriptionId === item.id).map((reminder) =>
                <div className="medication-reminder-row" key={reminder.id}>
                  <span><FiBell /> Daily at {formatTime(reminder.reminderTime)} · {formatDate(reminder.startDate)}–{formatDate(reminder.endDate)}</span>
                  <button type="button" className="text-button danger-text" onClick={() => deleteReminder(reminder.id)}>Remove</button>
                </div>)}
            </div>
            {selectedReminderPrescription === item.id ? <form className="dashboard-form medication-reminder-form"
              onSubmit={(event) => saveReminder(event, item.id)}>
              <label>Reminder time (24-hour, server local time)
                <input type="time" value={reminderDraft.reminderTime} required
                  onChange={(event) => setReminderDraft((draft) => ({ ...draft, reminderTime: event.target.value }))} />
              </label>
              <label>Start date
                <input type="date" min={localDateValue(new Date())} value={reminderDraft.startDate} required
                  onChange={(event) => setReminderDraft((draft) => ({ ...draft, startDate: event.target.value }))} />
              </label>
              <label>End date
                <input type="date" min={reminderDraft.startDate} value={reminderDraft.endDate} required
                  onChange={(event) => setReminderDraft((draft) => ({ ...draft, endDate: event.target.value }))} />
              </label>
              {reminderError && <Notice>{reminderError}</Notice>}
              <div><button type="submit" className="btn btn-primary" disabled={savingReminder}>
                {savingReminder ? 'Saving…' : 'Save daily reminder'}
              </button><button type="button" className="text-button" onClick={() => setSelectedReminderPrescription(null)}>Cancel</button></div>
            </form> : <button type="button" className="text-button medication-reminder-action"
              onClick={() => openReminderForm(item.id)}><FiBell /> Schedule daily reminder</button>}
          </article>
          : <article className="dashboard-panel medical-record-card" key={item.id}>
            <div className="panel-heading"><div><span className="eyebrow">{formatDate(item.createdAt)} · Visit #{item.appointmentId}</span><h2>{item.diagnosis}</h2></div><span className="panel-icon"><FiFileText /></span></div>
            <dl className="medical-record-fields">
              <Field label="Consultation notes" value={item.consultationNotes} />
              {item.treatmentPlan && <Field label="Treatment plan" value={item.treatmentPlan} />}
              {item.followUpRecommendations && <Field label="Follow-up" value={item.followUpRecommendations} />}
            </dl>
          </article>)}
      </div>
    ) : <EmptyState title={prescriptionsOnly ? 'No prescriptions yet' : 'No records yet'}>
      {prescriptionsOnly ? 'Prescriptions from your care team will appear here.' : 'Medical notes shared after your appointments will appear here.'}
    </EmptyState>}
  </div>;
}

function Field({ label, value }) {
  return <div><dt>{label}</dt><dd>{value}</dd></div>;
}
