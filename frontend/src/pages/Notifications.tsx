import { useEffect, useState } from 'react';
import { Bell, CheckCircle } from 'lucide-react';
import toast from 'react-hot-toast';
import api from '../api/apiClient';

interface Notification {
  id: number; title: string; message: string; type: string;
  read: boolean; sentAt: string;
}

const typeColor: Record<string, string> = {
  INFO: 'badge-info', WARNING: 'badge-warning', ALERT: 'badge-error',
  GRADE: 'badge-success', ASSIGNMENT: 'badge-primary',
};

export default function Notifications() {
  const [items, setItems]   = useState<Notification[]>([]);
  const [loading, setLoading] = useState(true);

  const load = () => {
    api.get('/notifications').then((r) => setItems(r.data)).finally(() => setLoading(false));
  };

  useEffect(() => { load(); }, []);

  const markRead = async (id: number) => {
    try {
      await api.patch(`/notifications/${id}/read`);
      setItems((prev) => prev.map((n) => n.id === id ? { ...n, read: true } : n));
    } catch {
      toast.error('Failed to mark as read');
    }
  };

  const unreadCount = items.filter((n) => !n.read).length;

  return (
    <div>
      <h1 className="text-2xl font-bold mb-1 flex items-center gap-2">
        <Bell className="text-primary" size={24} /> Notifications
      </h1>
      <p className="text-base-content/50 text-sm mb-6">
        {unreadCount > 0 ? `${unreadCount} unread` : 'All caught up'}
      </p>

      {loading ? (
        <div className="flex justify-center py-20"><span className="loading loading-spinner loading-lg" /></div>
      ) : (
        <div className="space-y-3">
          {items.map((n) => (
            <div key={n.id}
              className={`card bg-base-100 shadow-sm transition-opacity ${n.read ? 'opacity-60' : ''}`}
            >
              <div className="card-body p-4 flex-row items-start gap-4">
                <div className="flex-1">
                  <div className="flex items-center gap-2 mb-1">
                    <span className={`badge badge-sm ${typeColor[n.type] ?? 'badge-ghost'}`}>{n.type}</span>
                    <span className="text-xs text-base-content/40">
                      {new Date(n.sentAt).toLocaleString()}
                    </span>
                  </div>
                  <p className="font-semibold text-sm">{n.title}</p>
                  <p className="text-sm text-base-content/60 mt-0.5">{n.message}</p>
                </div>
                {!n.read && (
                  <button onClick={() => markRead(n.id)}
                    className="btn btn-ghost btn-xs gap-1 text-success shrink-0">
                    <CheckCircle size={14} /> Mark read
                  </button>
                )}
              </div>
            </div>
          ))}
          {items.length === 0 && (
            <div className="text-center py-20 text-base-content/40">
              <Bell size={40} className="mx-auto mb-3 opacity-30" />
              <p>No notifications yet.</p>
            </div>
          )}
        </div>
      )}
    </div>
  );
}
