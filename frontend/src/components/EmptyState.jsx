import { FiCalendar } from 'react-icons/fi';

export default function EmptyState({ title, children, action }) {
  return (
    <div className="empty-state">
      <span className="empty-icon"><FiCalendar /></span>
      <h3>{title}</h3>
      <p>{children}</p>
      {action}
    </div>
  );
}
