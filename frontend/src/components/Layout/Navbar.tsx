import { Bell } from 'lucide-react';
import { useAuthStore } from '../../store/authStore';
import { useEffect, useState } from 'react';
import api from '../../api/apiClient';

export default function Navbar() {
  const { name } = useAuthStore();
  const [unread, setUnread] = useState(0);

  useEffect(() => {
    api.get('/notifications/unread/count')
      .then((r) => setUnread(r.data.count ?? 0))
      .catch(() => {});
  }, []);

  return (
    <header className="h-14 bg-base-100 border-b border-base-200 flex items-center justify-end px-6 gap-4">
      <div className="indicator">
        <span className={`indicator-item badge badge-error badge-xs ${unread === 0 ? 'hidden' : ''}`}>
          {unread}
        </span>
        <a href="/notifications" className="btn btn-ghost btn-sm btn-circle">
          <Bell size={18} />
        </a>
      </div>
      <div className="avatar placeholder">
        <div className="bg-primary text-primary-content rounded-full w-8">
          <span className="text-xs">{name?.[0]?.toUpperCase()}</span>
        </div>
      </div>
      <span className="text-sm font-medium hidden sm:block">{name}</span>
    </header>
  );
}
