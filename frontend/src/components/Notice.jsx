import { FiAlertCircle, FiCheckCircle } from 'react-icons/fi';

export default function Notice({ children, tone = 'error' }) {
  return (
    <div className={`notice notice-${tone}`} role={tone === 'error' ? 'alert' : 'status'}>
      {tone === 'error' ? <FiAlertCircle aria-hidden="true" /> : <FiCheckCircle aria-hidden="true" />}
      <span>{children}</span>
    </div>
  );
}
