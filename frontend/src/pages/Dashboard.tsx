import { useEffect, useState } from 'react';
import { motion } from 'framer-motion';
import { Users, BookOpen, Bell, CheckCircle } from 'lucide-react';
import api from '../api/apiClient';
import { useAuthStore } from '../store/authStore';

interface Stats { totalStudents: number; openContactMessages: number; totalCourses: number; totalHolidays: number; }

const card = { hidden: { opacity: 0, y: 16 }, show: { opacity: 1, y: 0 } };
const container = { hidden: {}, show: { transition: { staggerChildren: 0.08 } } };

function StatCard({ label, value, icon: Icon, color }: { label: string; value: number; icon: any; color: string }) {
  return (
    <motion.div variants={card} className="card bg-base-100 shadow-md">
      <div className="card-body flex-row items-center gap-4 p-5">
        <div className={`p-3 rounded-xl ${color}`}>
          <Icon size={22} className="text-white" />
        </div>
        <div>
          <p className="text-2xl font-bold">{value}</p>
          <p className="text-sm text-base-content/60">{label}</p>
        </div>
      </div>
    </motion.div>
  );
}

export default function Dashboard() {
  const { isAdmin, name } = useAuthStore();
  const [stats, setStats] = useState<Stats | null>(null);
  const [unread, setUnread] = useState(0);

  useEffect(() => {
    if (isAdmin()) {
      api.get('/admin/dashboard/stats').then((r) => setStats(r.data)).catch(() => {});
    }
    api.get('/notifications/unread/count').then((r) => setUnread(r.data.count ?? 0)).catch(() => {});
  }, []);

  return (
    <div>
      <h1 className="text-2xl font-bold mb-1">Welcome back, {name}!</h1>
      <p className="text-base-content/50 mb-6 text-sm">Here's what's happening today.</p>

      {isAdmin() && stats && (
        <motion.div
          className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4 mb-8"
          variants={container} initial="hidden" animate="show"
        >
          <StatCard label="Total Students"     value={stats.totalStudents}       icon={Users}       color="bg-primary" />
          <StatCard label="Open Messages"       value={stats.openContactMessages} icon={Bell}        color="bg-warning" />
          <StatCard label="Courses"             value={stats.totalCourses}        icon={BookOpen}    color="bg-success" />
          <StatCard label="Holidays"            value={stats.totalHolidays}       icon={CheckCircle} color="bg-info" />
        </motion.div>
      )}

      {unread > 0 && (
        <div className="alert alert-info mb-4">
          <Bell size={18} />
          <span>You have <strong>{unread}</strong> unread notification{unread > 1 ? 's' : ''}.</span>
          <a href="/notifications" className="btn btn-sm btn-ghost ml-auto">View</a>
        </div>
      )}

      <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
        {[
          { href: '/courses',       label: 'Browse Courses',    desc: 'View all available courses',         color: 'btn-primary' },
          { href: '/grades',        label: 'My Grades',         desc: 'Check your academic performance',    color: 'btn-success' },
          { href: '/assignments',   label: 'Assignments',       desc: 'Upcoming and past assignments',       color: 'btn-warning' },
          { href: '/timetable',     label: 'Class Schedule',    desc: 'Your weekly timetable',               color: 'btn-info' },
        ].map(({ href, label, desc, color }) => (
          <a key={href} href={href} className="card bg-base-100 shadow-md hover:shadow-lg transition-shadow p-5 block">
            <h3 className="font-semibold mb-1">{label}</h3>
            <p className="text-sm text-base-content/50 mb-3">{desc}</p>
            <span className={`btn btn-sm ${color}`}>{label} →</span>
          </a>
        ))}
      </div>
    </div>
  );
}
