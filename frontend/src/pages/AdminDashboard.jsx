import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import { FiActivity, FiArrowUpRight, FiCalendar, FiHeart, FiPlus, FiRefreshCw, FiUsers } from 'react-icons/fi';
import { api, getApiError } from '../api/client.js';
import { formatDate, formatTime, fullName } from '../utils/format.js';
import { useToast } from '../context/ToastContext.jsx';
import EmptyState from '../components/EmptyState.jsx';
import LoadingState from '../components/LoadingState.jsx';
import Notice from '../components/Notice.jsx';
import PageHeading from '../components/PageHeading.jsx';
import StatusBadge from '../components/StatusBadge.jsx';

export function AdminOverview() {
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const refresh = useCallback(async () => {
    setError('');
    try {
      const [doctors, patients, appointments, specializations, report] = await Promise.all([
        api.get('/admin/doctors'), api.get('/admin/patients'),
        api.get('/admin/appointments'), api.get('/specializations'),
        api.get('/admin/reports/summary'),
      ]);
      setData({ doctors: doctors.data, patients: patients.data, appointments: appointments.data, specializations: specializations.data, report: report.data });
    } catch (failure) {
      setError(getApiError(failure));
    } finally {
      setLoading(false);
    }
  }, []);
  useEffect(() => { refresh(); }, [refresh]);

  const upcoming = useMemo(() => data?.appointments.filter((item) =>
    ['PENDING', 'CONFIRMED'].includes(item.status) && new Date(`${item.date}T${item.startTime}`) >= new Date()).length ?? 0, [data]);
  const pending = useMemo(() => data?.appointments.filter((item) => item.status === 'PENDING').length ?? 0, [data]);

  return <div className="dashboard-page">
    <PageHeading eyebrow="Northstar operations" title="Good to see you." description="A clear view of your practice and the people in your care."
      action={<button className="btn btn-quiet" onClick={refresh} type="button"><FiRefreshCw /> Refresh</button>} />
    {error && <Notice>{error}</Notice>}
    {loading ? <LoadingState label="Gathering your practice overview…" /> : data ? <>
      <div className="dashboard-stats admin-stats">
        <Stat icon={<FiHeart />} label="Active doctors" value={data.report.activeDoctors} note={`${data.report.doctors} doctor accounts`} link="/admin/doctors" />
        <Stat icon={<FiUsers />} label="Patients" value={data.report.patients} note="Registered patient accounts" link="/admin/patients" />
        <Stat icon={<FiCalendar />} label="All appointments" value={data.report.appointments} note="Across all statuses" link="/admin/appointments" />
        <Stat icon={<FiCalendar />} label="Upcoming visits" value={upcoming} note="Pending or confirmed visits" link="/admin/appointments" />
        <Stat icon={<FiActivity />} label="Needs attention" value={pending} note="Awaiting doctor response" link="/admin/appointments" />
      </div>
      <div className="admin-overview-grid">
        <section className="dashboard-panel admin-recent-panel"><div className="panel-heading"><div><span className="eyebrow">The latest</span><h2>Recent appointments</h2></div><Link className="text-button" to="/admin/appointments">See all <FiArrowUpRight /></Link></div>
          {data.appointments.length ? <div className="admin-recent-list">{data.appointments.slice(0, 5).map((appointment) => <div className="admin-recent-row" key={appointment.id}>
            <span className="table-avatar">{appointment.patientFirstName?.[0]}{appointment.patientLastName?.[0]}</span>
            <span className="admin-recent-person"><strong>{fullName({ firstName: appointment.patientFirstName, lastName: appointment.patientLastName })}</strong><small>with Dr. {fullName({ firstName: appointment.doctorFirstName, lastName: appointment.doctorLastName })}</small></span>
            <span className="admin-recent-date">{formatDate(appointment.date, { month: 'short', day: 'numeric' })}</span><StatusBadge status={appointment.status} />
          </div>)}</div> : <EmptyState title="A clean slate">New appointments will appear here.</EmptyState>}
        </section>
        <section className="dashboard-panel admin-quick-panel"><div className="panel-heading"><div><span className="eyebrow">Practice setup</span><h2>Quick links</h2></div></div>
          <Link className="quick-link" to="/admin/doctors"><span className="quick-link-icon"><FiHeart /></span><span><strong>Manage care team</strong><small>Add or update doctor profiles</small></span><FiArrowUpRight /></Link>
          <Link className="quick-link" to="/admin/specializations"><span className="quick-link-icon"><FiActivity /></span><span><strong>Manage specialties</strong><small>Organize your care services</small></span><FiArrowUpRight /></Link>
          <Link className="quick-link" to="/admin/patients"><span className="quick-link-icon"><FiUsers /></span><span><strong>Patient directory</strong><small>View registered patients</small></span><FiArrowUpRight /></Link>
          <Link className="quick-link" to="/admin/appointments"><span className="quick-link-icon"><FiCalendar /></span><span><strong>Appointments</strong><small>Review the full schedule</small></span><FiArrowUpRight /></Link>
        </section>
        <section className="dashboard-panel"><div className="panel-heading"><div><span className="eyebrow">Service overview</span><h2>Departments</h2></div></div>
          {data.report.departments.length ? <div className="admin-recent-list">{data.report.departments.map((department) => <div className="admin-recent-row" key={department.specializationId}>
            <span className="admin-recent-person"><strong>{department.name}</strong><small>{department.activeDoctors} active doctors</small></span>
            <span>{department.appointments} appointments</span>
          </div>)}</div> : <EmptyState title="No departments">Add a specialty to begin organizing services.</EmptyState>}
        </section>
      </div>
    </> : null}
  </div>;
}

export function AdminDoctorsPage() {
  const { notify } = useToast();
  const [doctors, setDoctors] = useState([]);
  const [specializations, setSpecializations] = useState([]);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const [editing, setEditing] = useState(null);
  const emptyForm = { firstName: '', lastName: '', email: '', password: '', specializationId: '', licenseNumber: '', bio: '', yearsExperience: '', active: true };
  const [form, setForm] = useState(emptyForm);

  const refresh = useCallback(async () => {
    setError('');
    try {
      const [doctorResponse, specializationResponse] = await Promise.all([
        api.get('/admin/doctors'), api.get('/specializations'),
      ]);
      setDoctors(doctorResponse.data);
      setSpecializations(specializationResponse.data);
    } catch (failure) { setError(getApiError(failure)); }
    finally { setLoading(false); }
  }, []);
  useEffect(() => { refresh(); }, [refresh]);

  function startEdit(doctor) {
    setEditing(doctor);
    const specialty = specializations.find((item) => item.name === doctor.specialization);
    setForm({ ...emptyForm, specializationId: String(specialty?.id || ''), licenseNumber: doctor.licenseNumber || '', bio: doctor.bio || '', yearsExperience: doctor.yearsExperience == null ? '' : String(doctor.yearsExperience), active: doctor.active });
    setError('');
  }

  function resetForm() { setEditing(null); setForm(emptyForm); setError(''); }
  function updateField(event) {
    const { name, value } = event.target;
    setForm((previous) => ({ ...previous, [name]: name === 'active' ? value === 'true' : value }));
  }

  async function submit(event) {
    event.preventDefault();
    setSaving(true);
    setError('');
    try {
      if (editing) {
        await api.put(`/admin/doctors/${editing.id}`, {
          specializationId: Number(form.specializationId),
          licenseNumber: form.licenseNumber.trim() || null,
          bio: form.bio.trim() || null,
          yearsExperience: form.yearsExperience === '' ? null : Number(form.yearsExperience),
          active: form.active,
        });
        notify('Doctor profile updated.');
      } else {
        await api.post('/admin/doctors', {
          firstName: form.firstName.trim(), lastName: form.lastName.trim(),
          email: form.email.trim(), password: form.password,
          specializationId: Number(form.specializationId),
          licenseNumber: form.licenseNumber.trim(), bio: form.bio.trim() || null,
          yearsExperience: form.yearsExperience === '' ? null : Number(form.yearsExperience),
        });
        notify('Doctor account created.');
      }
      resetForm();
      await refresh();
    } catch (failure) { setError(getApiError(failure)); }
    finally { setSaving(false); }
  }

  async function deactivate(doctor) {
    if (!window.confirm(`Deactivate Dr. ${fullName(doctor)}? Their appointment history will be retained.`)) return;
    setError('');
    try {
      await api.delete(`/admin/doctors/${doctor.id}`);
      notify('Doctor account deactivated.');
      await refresh();
    } catch (failure) { setError(getApiError(failure)); }
  }

  return <div className="dashboard-page">
    <PageHeading eyebrow="Practice directory" title="Your care team" description="Add and update doctor profiles and the specialties they bring to Northstar."
      action={!editing && <button className="btn btn-primary" type="button" onClick={() => { setEditing(null); document.getElementById('doctor-form')?.scrollIntoView({ behavior: 'smooth' }); }}><FiPlus /> Add doctor</button>} />
    {error && <Notice>{error}</Notice>}
    {editing && <DoctorForm title={`Update Dr. ${fullName(editing)}`} editing form={form} specializations={specializations} error={error}
      saving={saving} onChange={updateField} onSubmit={submit} onCancel={resetForm} />}
    {!editing && <DoctorForm title="Add a doctor" form={form} specializations={specializations} error="" saving={saving}
      onChange={updateField} onSubmit={submit} onCancel={resetForm} />}
    <section className="dashboard-panel admin-table-panel"><div className="panel-heading"><div><span className="eyebrow">People who care</span><h2>Doctor directory</h2></div><span className="table-count">{doctors.length} accounts</span></div>
      {loading ? <LoadingState compact label="Loading doctor directory…" /> : doctors.length ? <div className="table-scroll"><table className="data-table"><thead><tr><th>Doctor</th><th>Specialty</th><th>License</th><th>Status</th><th>Actions</th></tr></thead><tbody>
        {doctors.map((doctor) => <tr key={doctor.id}><td><div className="table-person"><span className="table-avatar">{doctor.firstName?.[0]}{doctor.lastName?.[0]}</span><span><strong>Dr. {fullName(doctor)}</strong><small>{doctor.email}</small></span></div></td><td>{doctor.specialization}</td><td>{doctor.licenseNumber}</td><td><span className={`status-badge ${doctor.active ? 'status-confirmed' : 'status-cancelled'}`}>{doctor.active ? 'Active' : 'Inactive'}</span></td><td><div className="table-actions"><button className="text-button" onClick={() => { startEdit(doctor); document.getElementById('doctor-form')?.scrollIntoView({ behavior: 'smooth' }); }} type="button">Edit</button>{doctor.active && <button className="text-button danger-text" onClick={() => deactivate(doctor)} type="button">Deactivate</button>}</div></td></tr>)}
      </tbody></table></div> : <EmptyState title="Your directory is ready">Add a doctor to start building your care team.</EmptyState>}
    </section>
  </div>;
}

function DoctorForm({ title, editing, form, specializations, saving, onChange, onSubmit, onCancel }) {
  return <section className="dashboard-panel admin-form-panel" id="doctor-form"><div className="panel-heading"><div><span className="eyebrow">{editing ? 'Update profile' : 'Grow your care team'}</span><h2>{title}</h2></div>{editing && <button type="button" className="text-button" onClick={onCancel}>Cancel edit</button>}</div>
    {!specializations.length ? <Notice tone="error">Add a specialization before creating a doctor profile. <Link to="/admin/specializations">Manage specialties</Link></Notice> :
      <form className="dashboard-form admin-form-grid" onSubmit={onSubmit}>
        {!editing && <><div><label htmlFor="doctor-first">First name</label><input id="doctor-first" name="firstName" maxLength="80" value={form.firstName} onChange={onChange} required /></div>
          <div><label htmlFor="doctor-last">Last name</label><input id="doctor-last" name="lastName" maxLength="80" value={form.lastName} onChange={onChange} required /></div>
          <div><label htmlFor="doctor-email">Email address</label><input id="doctor-email" name="email" type="email" maxLength="254" value={form.email} onChange={onChange} required /></div>
          <div><label htmlFor="doctor-password">Temporary password</label><input id="doctor-password" name="password" type="password" minLength="12" maxLength="72" value={form.password} onChange={onChange} required /><span className="field-hint">At least 12 characters. Share securely with the doctor.</span></div></>}
        <div><label htmlFor="doctor-specialization">Specialty</label><select id="doctor-specialization" name="specializationId" value={form.specializationId} onChange={onChange} required><option value="">Choose a specialty</option>{specializations.map((item) => <option value={item.id} key={item.id}>{item.name}</option>)}</select></div>
        <div><label htmlFor="doctor-license">License number</label><input id="doctor-license" name="licenseNumber" maxLength="80" value={form.licenseNumber} onChange={onChange} required={!editing} /></div>
        <div><label htmlFor="doctor-experience">Years of experience</label><input id="doctor-experience" name="yearsExperience" type="number" min="0" max="80" value={form.yearsExperience} onChange={onChange} /></div>
        {editing && <div><label htmlFor="doctor-status">Account status</label><select id="doctor-status" name="active" value={String(form.active)} onChange={onChange}><option value="true">Active</option><option value="false">Inactive</option></select></div>}
        <div className="form-grid-span"><label htmlFor="doctor-bio">Care approach / bio</label><textarea id="doctor-bio" name="bio" maxLength="2000" rows="3" value={form.bio} onChange={onChange} /></div>
        <div className="form-grid-span form-actions"><button className="btn btn-primary" type="submit" disabled={saving}>{saving ? 'Saving…' : editing ? 'Save doctor profile' : 'Create doctor account'} <FiArrowUpRight /></button>{editing && <button className="btn btn-quiet" type="button" onClick={onCancel}>Cancel</button>}</div>
      </form>}
  </section>;
}

export function AdminPatientsPage() {
  const { notify } = useToast();
  const [patients, setPatients] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [search, setSearch] = useState('');
  const refresh = useCallback(async () => {
    setError('');
    try { const { data } = await api.get('/admin/patients'); setPatients(data); }
    catch (failure) { setError(getApiError(failure)); }
    finally { setLoading(false); }
  }, []);
  useEffect(() => { refresh(); }, [refresh]);
  const filtered = patients.filter((item) => `${item.firstName} ${item.lastName} ${item.email}`.toLowerCase().includes(search.toLowerCase()));

  async function changePatientStatus(patient) {
    const active = !patient.active;
    if (!window.confirm(`${active ? 'Reactivate' : 'Deactivate'} the account for ${fullName(patient)}? Appointment history will remain.`)) return;
    setError('');
    try {
      await api.patch(`/admin/patients/${patient.id}`, { active });
      notify(`Patient account ${active ? 'reactivated' : 'deactivated'}.`);
      await refresh();
    }
    catch (failure) { setError(getApiError(failure)); }
  }

  return <div className="dashboard-page"><PageHeading eyebrow="People in your care" title="Patient directory" description="View patient accounts and keep their appointment history intact." />
    {error && <Notice>{error}</Notice>}
    <section className="dashboard-panel admin-table-panel"><div className="panel-heading"><div><span className="eyebrow">Northstar community</span><h2>Patients</h2></div><input className="table-search" aria-label="Search patients" placeholder="Search patients…" value={search} onChange={(event) => setSearch(event.target.value)} /></div>
      {loading ? <LoadingState compact label="Loading patient directory…" /> : filtered.length ? <div className="table-scroll"><table className="data-table"><thead><tr><th>Patient</th><th>Date of birth</th><th>Phone</th><th>Status</th><th>Actions</th></tr></thead><tbody>
        {filtered.map((patient) => <tr key={patient.id}><td><div className="table-person"><span className="table-avatar">{patient.firstName?.[0]}{patient.lastName?.[0]}</span><span><strong>{fullName(patient)}</strong><small>{patient.email}</small></span></div></td><td>{formatDate(patient.dateOfBirth)}</td><td>{patient.phoneNumber || '—'}</td><td><span className={`status-badge ${patient.active ? 'status-confirmed' : 'status-cancelled'}`}>{patient.active ? 'Active' : 'Inactive'}</span></td><td><button className={`text-button ${patient.active ? 'danger-text' : ''}`} type="button" onClick={() => changePatientStatus(patient)}>{patient.active ? 'Deactivate' : 'Reactivate'}</button></td></tr>)}
      </tbody></table></div> : <EmptyState title={search ? 'No patients match that search' : 'No patient accounts yet'}>{search ? 'Try another name or email.' : 'Newly registered patients will appear here.'}</EmptyState>}
    </section>
  </div>;
}

export function AdminSpecializationsPage() {
  const { notify } = useToast();
  const [specializations, setSpecializations] = useState([]);
  const [form, setForm] = useState({ name: '', description: '' });
  const [editingId, setEditingId] = useState(null);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const refresh = useCallback(async () => {
    setError('');
    try { const { data } = await api.get('/specializations'); setSpecializations(data); }
    catch (failure) { setError(getApiError(failure)); }
    finally { setLoading(false); }
  }, []);
  useEffect(() => { refresh(); }, [refresh]);
  function edit(item) { setEditingId(item.id); setForm({ name: item.name, description: item.description || '' }); }
  function reset() { setEditingId(null); setForm({ name: '', description: '' }); setError(''); }

  async function submit(event) {
    event.preventDefault();
    setSaving(true);
    setError('');
    try {
      if (editingId) {
        await api.put(`/admin/specializations/${editingId}`, { name: form.name.trim(), description: form.description.trim() || null });
        notify('Specialty updated.');
      } else {
        await api.post('/admin/specializations', { name: form.name.trim(), description: form.description.trim() || null });
        notify('Specialty added.');
      }
      reset();
      await refresh();
    } catch (failure) { setError(getApiError(failure)); }
    finally { setSaving(false); }
  }

  async function remove(item) {
    if (!window.confirm(`Remove ${item.name}? The backend will prevent deletion when doctors are assigned to it.`)) return;
    setError('');
    try { await api.delete(`/admin/specializations/${item.id}`); notify('Specialty removed.'); await refresh(); }
    catch (failure) { setError(getApiError(failure)); }
  }

  return <div className="dashboard-page"><PageHeading eyebrow="Your services" title="Specialties" description="Manage the specialties patients use to find their care team." />
    {error && <Notice>{error}</Notice>}
    <div className="admin-specialty-layout">
      <section className="dashboard-panel"><div className="panel-heading"><div><span className="eyebrow">{editingId ? 'Update service' : 'Add a service'}</span><h2>{editingId ? 'Edit specialty' : 'New specialty'}</h2></div><span className="panel-icon"><FiActivity /></span></div>
        <form className="dashboard-form" onSubmit={submit}><label htmlFor="specialty-name">Specialty name</label><input id="specialty-name" maxLength="100" placeholder="e.g. Cardiology" value={form.name} onChange={(event) => setForm({ ...form, name: event.target.value })} required />
          <label htmlFor="specialty-description">Description <span className="optional-label">Optional</span></label><textarea id="specialty-description" rows="4" maxLength="500" placeholder="How this specialty supports patients" value={form.description} onChange={(event) => setForm({ ...form, description: event.target.value })} />
          <button type="submit" className="btn btn-primary btn-full" disabled={saving}>{saving ? 'Saving…' : editingId ? 'Save specialty' : 'Add specialty'} <FiArrowUpRight /></button>
          {editingId && <button type="button" className="btn btn-quiet btn-full" onClick={reset}>Cancel edit</button>}</form>
      </section>
      <section className="dashboard-panel"><div className="panel-heading"><div><span className="eyebrow">Help people find care</span><h2>Current specialties</h2></div><span className="table-count">{specializations.length} services</span></div>
        {loading ? <LoadingState compact label="Loading specialties…" /> : specializations.length ? <div className="specialty-admin-list">{specializations.map((item) => <article className="specialty-admin-card" key={item.id}><span className="specialty-mark"><FiHeart /></span><div><strong>{item.name}</strong><p>{item.description || 'Care from a team that puts you first.'}</p></div><div className="specialty-actions"><button className="text-button" type="button" onClick={() => edit(item)}>Edit</button><button className="text-button danger-text" type="button" onClick={() => remove(item)}>Remove</button></div></article>)}</div> : <EmptyState title="No specialties added">Add a specialty so patients can find their care team.</EmptyState>}
      </section>
    </div>
  </div>;
}

export function AdminAppointmentsPage() {
  const { notify } = useToast();
  const [appointments, setAppointments] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [filter, setFilter] = useState('ALL');
  const [savingId, setSavingId] = useState(null);
  const refresh = useCallback(async () => {
    setError('');
    try { const { data } = await api.get('/admin/appointments'); setAppointments(data); }
    catch (failure) { setError(getApiError(failure)); }
    finally { setLoading(false); }
  }, []);
  useEffect(() => { refresh(); }, [refresh]);
  const filtered = filter === 'ALL' ? appointments : appointments.filter((item) => item.status === filter);
  const canComplete = (appointment) => appointment.status === 'CONFIRMED'
    && new Date(`${appointment.date}T${appointment.endTime}`) <= new Date();
  const nextStatus = (appointment) => appointment.status === 'PENDING'
    ? ['CONFIRMED', 'REJECTED', 'CANCELLED']
    : appointment.status === 'CONFIRMED'
      ? ['CANCELLED', ...(canComplete(appointment) ? ['COMPLETED'] : [])]
      : [];

  async function changeStatus(appointment, status) {
    setSavingId(appointment.id);
    setError('');
    try {
      await api.patch(`/admin/appointments/${appointment.id}`, { status });
      notify(`Appointment updated to ${status.toLowerCase()}.`);
      await refresh();
    } catch (failure) { setError(getApiError(failure)); }
    finally { setSavingId(null); }
  }

  return <div className="dashboard-page"><PageHeading eyebrow="Across the practice" title="Appointments" description="Review patient visits and apply valid appointment status updates."
    action={<button className="btn btn-quiet" type="button" onClick={refresh}><FiRefreshCw /> Refresh</button>} />
    {error && <Notice>{error}</Notice>}
    <section className="dashboard-panel admin-table-panel"><div className="panel-heading"><div><span className="eyebrow">Every visit matters</span><h2>Appointment schedule</h2></div>
      <select className="table-filter" aria-label="Filter appointments by status" value={filter} onChange={(event) => setFilter(event.target.value)}>
        {['ALL', 'PENDING', 'CONFIRMED', 'CANCELLED', 'COMPLETED', 'REJECTED'].map((value) => <option key={value} value={value}>{value === 'ALL' ? 'All statuses' : titleCase(value)}</option>)}
      </select>
    </div>
      {loading ? <LoadingState compact label="Loading appointments…" /> : filtered.length ? <div className="table-scroll"><table className="data-table"><thead><tr><th>Patient</th><th>Doctor</th><th>Date & time</th><th>Status</th><th>Update status</th></tr></thead><tbody>
        {filtered.map((item) => { const transitions = nextStatus(item); return <tr key={item.id}><td><div className="table-person"><span className="table-avatar">{item.patientFirstName?.[0]}{item.patientLastName?.[0]}</span><span><strong>{fullName({ firstName: item.patientFirstName, lastName: item.patientLastName })}</strong><small>{item.patientEmail}</small></span></div></td>
          <td><span className="table-main">Dr. {fullName({ firstName: item.doctorFirstName, lastName: item.doctorLastName })}</span><small className="table-sub">{item.specialization}</small></td>
          <td><span className="table-main">{formatDate(item.date)}</span><small className="table-sub">{formatTime(item.startTime)} – {formatTime(item.endTime)}</small></td><td><StatusBadge status={item.status} /></td>
          <td><div className="table-actions">{transitions.map((status) => <button key={status} className={`mini-status-button ${status === 'CANCELLED' || status === 'REJECTED' ? 'danger-text' : ''}`} type="button" disabled={savingId === item.id} onClick={() => changeStatus(item, status)}>{titleCase(status)}</button>)}
            {!transitions.length && <span className="table-no-action">No further actions</span>}</div></td></tr>; })}
      </tbody></table></div> : <EmptyState title={filter === 'ALL' ? 'No appointments yet' : `No ${titleCase(filter).toLowerCase()} appointments`}>Appointments will appear here as patients book visits.</EmptyState>}
    </section>
  </div>;
}

function Stat({ icon, label, value, note, link }) {
  return <Link className="stat-card stat-card-link" to={link}><span className="stat-icon">{icon}</span><span className="stat-label">{label}</span><strong>{value}</strong><span className="stat-note">{note}</span><FiArrowUpRight className="stat-arrow" /></Link>;
}

function titleCase(value) {
  return value.charAt(0) + value.slice(1).toLowerCase();
}
