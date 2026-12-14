import { Link } from 'react-router-dom';
import { FiArrowUpRight, FiHeart } from 'react-icons/fi';
import { fullName } from '../utils/format.js';

const colors = ['avatar-aqua', 'avatar-blue', 'avatar-lilac', 'avatar-peach'];

export default function DoctorCard({ doctor, index = 0 }) {
  const initials = `${doctor.firstName?.[0] || ''}${doctor.lastName?.[0] || ''}`;
  return (
    <article className="doctor-card">
      <div className={`doctor-card-art ${colors[index % colors.length]}`}>
        <div className="doctor-art-orbit" />
        <div className="doctor-avatar">{initials}</div>
        <span className="doctor-available"><span /> Northstar care team</span>
        <span className="favorite-button" aria-hidden="true"><FiHeart /></span>
      </div>
      <div className="doctor-card-body">
        <span className="doctor-specialty">{doctor.specialization}</span>
        <h3>Dr. {fullName(doctor)}</h3>
        <p>{doctor.bio || `Thoughtful, patient-first ${doctor.specialization?.toLowerCase()} care.`}</p>
        <div className="doctor-card-bottom">
          <span className="license-label">Licensed physician</span>
          <Link className="circle-link" to={`/doctors/${doctor.id}`} aria-label={`View Dr. ${fullName(doctor)}`}>
            <FiArrowUpRight />
          </Link>
        </div>
      </div>
    </article>
  );
}
