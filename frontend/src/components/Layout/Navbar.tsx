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
    <header className="h-14 bg-[#11121a] border-b border-white/5 flex items-center justify-end px-6 gap-4">
      <div className="indicator">
        <span className={`indicator-item badge badge-error badge-xs ${unread === 0 ? 'hidden' : ''}`}>
          {unread}
        </span>
        <a href="/notifications" className="btn btn-ghost btn-sm btn-circle text-gray-400 hover:text-white hover:bg-white/5">
          <Bell size={18} />
        </a>
      </div>
      <div className="avatar placeholder">
        <div className="bg-gradient-to-tr from-[#8b5cf6] to-[#06b6d4] text-white rounded-full w-8 shadow-md">
          <span className="text-xs font-semibold">{name?.[0]?.toUpperCase()}</span>
        </div>
      </div>
      <span className="text-sm font-medium text-gray-300 hidden sm:block">{name}</span>
    </header>
  );
}
