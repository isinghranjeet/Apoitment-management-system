import { useCallback, useEffect, useState } from 'react';
import { FiBell, FiCheck } from 'react-icons/fi';
import { api, getApiError } from '../api/client.js';
import EmptyState from '../components/EmptyState.jsx';
import LoadingState from '../components/LoadingState.jsx';
import Notice from '../components/Notice.jsx';
import PageHeading from '../components/PageHeading.jsx';
import { useToast } from '../context/ToastContext.jsx';
import { formatDate } from '../utils/format.js';

export default function NotificationsPage() {
  const { notify } = useToast();
  const [notifications, setNotifications] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [savingId, setSavingId] = useState(null);

  const refresh = useCallback(async () => {
    setError('');
    try {
      const { data } = await api.get('/notifications');
      setNotifications(data);
    } catch (failure) {
      setError(getApiError(failure));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => { refresh(); }, [refresh]);

  async function markRead(notification) {
    if (notification.readAt) return;
    setSavingId(notification.id);
    setError('');
    try {
      const { data } = await api.patch(`/notifications/${notification.id}/read`);
      setNotifications((items) => items.map((item) => item.id === data.id ? data : item));
    } catch (failure) {
      const message = getApiError(failure);
      setError(message);
      notify(message, 'error');
    } finally {
      setSavingId(null);
    }
  }

  return <div className="dashboard-page">
    <PageHeading eyebrow="Stay up to date" title="Notifications" description="Appointment updates and important messages for your account."
      action={<button className="btn btn-quiet" type="button" onClick={refresh}><FiBell /> Refresh</button>} />
    {error && <Notice>{error}</Notice>}
    <section className="dashboard-panel admin-table-panel">
      <div className="panel-heading"><div><span className="eyebrow">Your inbox</span><h2>Recent updates</h2></div>
        <span className="table-count">{notifications.filter((item) => !item.readAt).length} unread</span></div>
      {loading ? <LoadingState compact label="Loading notifications…" /> : notifications.length ? (
        <div className="appointment-list">
          {notifications.map((item) => <article className={`appointment-row notification-row ${item.readAt ? 'notification-read' : ''}`} key={item.id}>
            <div className="notification-icon"><FiBell /></div>
            <div className="appointment-details"><span className="appointment-type">{item.notificationType.replaceAll('_', ' ')}</span>
              <h3>{item.title}</h3><span className="appointment-reason">{item.message}</span>
              <span className="appointment-meta">{formatDate(item.createdAt?.slice(0, 10))}</span>
            </div>
            {!item.readAt && <button className="text-button" type="button" disabled={savingId === item.id} onClick={() => markRead(item)}>
              <FiCheck /> {savingId === item.id ? 'Saving…' : 'Mark read'}
            </button>}
          </article>)}
        </div>
      ) : <EmptyState title="You're all caught up">New appointment updates will appear here.</EmptyState>}
    </section>
  </div>;
}
