import { NavLink } from 'react-router-dom';
import { useAuthStore } from '../../store/authStore';
import {
  LayoutDashboard, BookOpen, GraduationCap, ClipboardList,
  Calendar, Bell, LogOut, Brain, TrendingUp, FileText, CalendarCog,
  Cpu, AlertOctagon
} from 'lucide-react';

const navBase = [
  { to: '/dashboard',     label: 'Dashboard',    icon: LayoutDashboard },
  { to: '/courses',       label: 'Courses',       icon: BookOpen },
  { to: '/grades',        label: 'Grades',        icon: GraduationCap },
  { to: '/assignments',   label: 'Assignments',   icon: ClipboardList },
  { to: '/timetable',     label: 'Timetable',     icon: Calendar },
  { to: '/notifications', label: 'Notifications', icon: Bell },
  { to: '/tutor',         label: 'AI Tutor',      icon: Brain },
  { to: '/predictions',   label: 'AI Insights',   icon: TrendingUp },
  { to: '/exams',         label: 'Exams',         icon: FileText },
];

const navAdmin = [
  { to: '/timetable-generator', label: 'AI Timetable',  icon: CalendarCog },
  { to: '/campus-twin',         label: 'Campus Twin',    icon: Cpu },
  { to: '/anomaly-dashboard',   label: 'Anomaly Detect', icon: AlertOctagon },
];

export default function Sidebar() {
  const { name, role, logout } = useAuthStore();
  const isAdmin = role === 'ADMIN';
  const items = isAdmin ? [...navBase, ...navAdmin] : navBase;

  return (
    <aside className="w-64 bg-[#11121a] border-r border-white/5 flex flex-col">
      {/* Logo */}
      <div className="p-6 border-b border-white/5">
        <h1 className="text-lg font-bold tracking-tight bg-gradient-to-r from-[#8b5cf6] to-[#06b6d4] bg-clip-text text-transparent font-display">
          AI Campus Manager
        </h1>
        <p className="text-[10px] text-gray-500 font-mono tracking-wider uppercase mt-1">{role}</p>
      </div>

      {/* Nav */}
      <nav className="flex-1 p-3 space-y-1 overflow-y-auto">
        {items.map(({ to, label, icon: Icon }) => (
          <NavLink
            key={to}
            to={to}
            className={({ isActive }) =>
              `flex items-center gap-3 px-4 py-2.5 rounded-lg text-sm font-medium transition-all duration-200
               ${isActive 
                 ? 'bg-gradient-to-r from-[#8b5cf6]/20 to-[#06b6d4]/10 text-white border-l-4 border-[#8b5cf6]' 
                 : 'text-gray-400 hover:text-white hover:bg-white/5'}`
            }
          >
            <Icon size={18} />
            {label}
          </NavLink>
        ))}
      </nav>

      {/* User footer */}
      <div className="p-4 border-t border-white/5">
        <p className="text-sm font-medium text-gray-300 truncate">{name}</p>
        <button
          onClick={logout}
          className="flex items-center gap-2 text-xs text-rose-400 mt-2 hover:text-rose-300 transition-colors"
        >
          <LogOut size={14} /> Sign out
        </button>
      </div>
    </aside>
  );
}
