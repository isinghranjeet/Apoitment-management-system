import { useEffect, useMemo, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { FiArrowUpRight, FiClock, FiSearch, FiSliders } from 'react-icons/fi';
import { api, getApiError } from '../api/client.js';
import DoctorCard from '../components/DoctorCard.jsx';
import LoadingState from '../components/LoadingState.jsx';
import Notice from '../components/Notice.jsx';
import EmptyState from '../components/EmptyState.jsx';
import { formatDate, formatTime, localDateValue } from '../utils/format.js';

export default function DoctorsPage() {
  const [searchParams, setSearchParams] = useSearchParams();
  const [search, setSearch] = useState('');
  const [specialization, setSpecialization] = useState(searchParams.get('specialization') || '');
  const [doctors, setDoctors] = useState([]);
  const [specializations, setSpecializations] = useState([]);
  const [sort, setSort] = useState('name-asc');
  const [suggestions, setSuggestions] = useState(null);
  const [suggestionsLoading, setSuggestionsLoading] = useState(false);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    let active = true;
    api.get('/specializations').then(({ data }) => { if (active) setSpecializations(data); })
      .catch(() => { if (active) setSpecializations([]); });
    return () => { active = false; };
  }, []);

  useEffect(() => {
    let active = true;
    setLoading(true);
    setError('');
    api.get('/doctors', { params: specialization ? { specialization } : {} })
      .then(({ data }) => { if (active) setDoctors(data); })
      .catch((reason) => { if (active) setError(getApiError(reason)); })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [specialization]);

  const filtered = useMemo(() => {
    const query = search.trim().toLowerCase();
    const matches = !query ? doctors : doctors.filter((doctor) =>
      [doctor.firstName, doctor.lastName, doctor.specialization, doctor.bio]
        .some((value) => value?.toLowerCase().includes(query)));
    return [...matches].sort((a, b) => {
      if (sort === 'name-desc') return `${b.lastName} ${b.firstName}`.localeCompare(`${a.lastName} ${a.firstName}`);
      if (sort === 'specialization') return a.specialization.localeCompare(b.specialization)
        || `${a.lastName} ${a.firstName}`.localeCompare(`${b.lastName} ${b.firstName}`);
      if (sort === 'experience') return (b.yearsExperience || 0) - (a.yearsExperience || 0)
        || `${a.lastName} ${a.firstName}`.localeCompare(`${b.lastName} ${b.firstName}`);
      return `${a.lastName} ${a.firstName}`.localeCompare(`${b.lastName} ${b.firstName}`);
    });
  }, [doctors, search, sort]);

  function chooseSpecialization(event) {
    const next = event.target.value;
    setSpecialization(next);
    if (next) setSearchParams({ specialization: next });
    else setSearchParams({});
  }

  async function findSuggestions() {
    setSuggestionsLoading(true);
    setError('');
    try {
      const { data } = await api.get('/doctors/availability/suggestions', {
        params: { from: localDateValue(new Date()), days: 14, ...(specialization ? { specialization } : {}) },
      });
      setSuggestions(data);
    } catch (failure) {
      setError(getApiError(failure));
    } finally {
      setSuggestionsLoading(false);
    }
  }

  return (
    <div className="directory-page">
      <section className="directory-hero">
        <div className="directory-hero-inner">
          <span className="eyebrow eyebrow-light">The people behind your care</span>
          <h1>Meet your<br /><em>Northstar doctor.</em></h1>
          <p>Thoughtful experts, here to listen first and help you feel your best.</p>
          <div className="directory-search">
            <FiSearch />
            <input aria-label="Search doctors" placeholder="Search a name or specialty" value={search}
              onChange={(event) => setSearch(event.target.value)} />
            <span className="search-divider" />
            <FiSliders />
            <select aria-label="Filter by specialty" value={specialization} onChange={chooseSpecialization}>
              <option value="">All specialties</option>
              {specializations.map((item) => <option value={item.name} key={item.id}>{item.name}</option>)}
            </select>
            <select aria-label="Sort doctors" value={sort} onChange={(event) => setSort(event.target.value)}>
              <option value="name-asc">Name A–Z</option><option value="name-desc">Name Z–A</option>
              <option value="specialization">Specialty</option><option value="experience">Experience</option>
            </select>
          </div>
          <span className="directory-count">{loading ? 'Finding your care team…' : `${doctors.length} ${doctors.length === 1 ? 'specialist' : 'specialists'} ready to meet you`}</span>
          <button type="button" className="btn btn-light" onClick={findSuggestions} disabled={suggestionsLoading}>
            <FiClock /> {suggestionsLoading ? 'Finding times…' : 'Suggest next available visits'}
          </button>
        </div>
        <div className="directory-hero-art"><div /><span>GOOD CARE STARTS WITH GOOD PEOPLE.</span></div>
      </section>
      <section className="directory-results section-wrap">
        {error && <Notice>{error}</Notice>}
        {suggestions && <section className="dashboard-panel"><div className="panel-heading"><div><span className="eyebrow">Smart scheduling</span><h2>Next available visits</h2></div></div>
          {suggestions.length ? <div className="appointment-list">{suggestions.map((slot) => <article className="appointment-row" key={slot.availabilityId}>
            <div className="appointment-details"><span className="appointment-type">{slot.specialization}</span>
              <h3>Dr. {slot.doctorFirstName} {slot.doctorLastName}</h3>
              <span className="appointment-meta"><FiClock /> {formatDate(slot.date)} · {formatTime(slot.startTime)}–{formatTime(slot.endTime)}</span>
            </div><Link className="text-button" to={`/doctors/${slot.doctorId}?date=${slot.date}`}>Choose this visit <FiArrowUpRight /></Link>
          </article>)}</div> : <EmptyState title="No open visits found">There are no available times in the next 14 days. Try another specialty or search again later.</EmptyState>}
        </section>}
        {loading ? <LoadingState label="Finding your care team…" /> : filtered.length ? (
          <><div className="results-topline"><span>Our care team</span><span>{filtered.length} results</span></div>
            <div className="doctor-grid">{filtered.map((doctor, index) => <DoctorCard doctor={doctor} index={index} key={doctor.id} />)}</div></>
        ) : !error ? <EmptyState title="No specialists found">Try another name or choose a different specialty.
          <Link to="/doctors" className="text-link">Clear search <FiArrowUpRight /></Link>
        </EmptyState> : null}
      </section>
    </div>
  );
}
