import { useEffect, useState } from 'react';
import { motion, AnimatePresence } from 'framer-motion';
import { Users, BookOpen, Bell, CheckCircle, ShieldAlert, RefreshCw, ChevronDown, ChevronUp } from 'lucide-react';
import api from '../api/apiClient';
import { useAuthStore } from '../store/authStore';

interface Stats { totalStudents: number; openContactMessages: number; totalCourses: number; totalHolidays: number; }
interface Intervention {
  id: number; studentName: string; studentEmail: string;
  interventionType: string; triggerReason: string; aiMessage: string;
  status: string; createdAt: string;
}

const card = { hidden: { opacity: 0, y: 16 }, show: { opacity: 1, y: 0 } };
const container = { hidden: {}, show: { transition: { staggerChildren: 0.08 } } };

const INTERVENTION_COLORS: Record<string, string> = {
  COMBINED:           'badge-error',
  FAILING_GRADE:      'badge-warning',
  LOW_ATTENDANCE:     'badge-info',
  MISSING_ASSIGNMENTS:'badge-secondary',
};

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

function InterventionCard({ item }: { item: Intervention }) {
  const [expanded, setExpanded] = useState(false);
  return (
    <div className="card bg-base-100 shadow-sm border border-base-200">
      <div className="card-body p-4">
        <div className="flex items-start justify-between gap-2">
          <div className="flex-1">
            <div className="flex items-center gap-2 flex-wrap">
              <span className="font-semibold text-sm">{item.studentName}</span>
              <span className={`badge badge-sm ${INTERVENTION_COLORS[item.interventionType] ?? 'badge-ghost'}`}>
                {item.interventionType.replace('_', ' ')}
              </span>
              <span className="badge badge-sm badge-outline">{item.status}</span>
            </div>
            <p className="text-xs text-base-content/50 mt-0.5">{item.triggerReason}</p>
          </div>
          <button onClick={() => setExpanded(e => !e)} className="btn btn-ghost btn-xs">
            {expanded ? <ChevronUp size={14} /> : <ChevronDown size={14} />}
          </button>
        </div>
        <AnimatePresence>
          {expanded && (
            <motion.div
              initial={{ opacity: 0, height: 0 }} animate={{ opacity: 1, height: 'auto' }}
              exit={{ opacity: 0, height: 0 }} className="mt-3"
            >
              <p className="text-xs bg-base-200 rounded-lg p-3 leading-relaxed">{item.aiMessage}</p>
              <p className="text-xs text-base-content/40 mt-1">
                Sent: {new Date(item.createdAt).toLocaleString()}
              </p>
            </motion.div>
          )}
        </AnimatePresence>
      </div>
    </div>
  );
}

export default function Dashboard() {
  const { isAdmin, name } = useAuthStore();
  const [stats, setStats]                   = useState<Stats | null>(null);
  const [unread, setUnread]                 = useState(0);
  const [interventions, setInterventions]   = useState<Intervention[]>([]);
  const [scanning, setScanning]             = useState(false);
  const [scanResult, setScanResult]         = useState<{ scannedStudents: number; interventionsSent: number } | null>(null);

  useEffect(() => {
    if (isAdmin()) {
      api.get('/admin/dashboard/stats').then((r) => setStats(r.data)).catch(() => {});
      fetchInterventions();
    }
    api.get('/notifications/unread/count').then((r) => setUnread(r.data.count ?? 0)).catch(() => {});
  }, []);

  const fetchInterventions = () => {
    api.get('/campus-monitor/interventions/today').then((r) => setInterventions(r.data)).catch(() => {});
  };

  const triggerScan = async () => {
    setScanning(true);
    setScanResult(null);
    try {
      const r = await api.post('/campus-monitor/interventions/trigger-scan');
      setScanResult(r.data);
      fetchInterventions();
    } catch {
      /* silently handled */
    } finally {
      setScanning(false);
    }
  };

  return (
    <div>
      <h1 className="text-2xl font-bold mb-1">Welcome back, {name}!</h1>
      <p className="text-base-content/50 mb-6 text-sm">Here's what's happening today.</p>

      {isAdmin() && stats && (
        <motion.div
          className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4 mb-8"
          variants={container} initial="hidden" animate="show"
        >
          <StatCard label="Total Students"   value={stats.totalStudents}       icon={Users}       color="bg-primary" />
          <StatCard label="Open Messages"    value={stats.openContactMessages} icon={Bell}        color="bg-warning" />
          <StatCard label="Courses"          value={stats.totalCourses}        icon={BookOpen}    color="bg-success" />
          <StatCard label="Holidays"         value={stats.totalHolidays}       icon={CheckCircle} color="bg-info" />
        </motion.div>
      )}

      {unread > 0 && (
        <div className="alert alert-info mb-4">
          <Bell size={18} />
          <span>You have <strong>{unread}</strong> unread notification{unread > 1 ? 's' : ''}.</span>
          <a href="/notifications" className="btn btn-sm btn-ghost ml-auto">View</a>
        </div>
      )}

      {/* ── Autonomous Monitor (admin only) ───────────────────────────────── */}
      {isAdmin() && (
        <motion.div
          className="card bg-base-100 shadow-md mb-6"
          initial={{ opacity: 0, y: 12 }} animate={{ opacity: 1, y: 0 }} transition={{ delay: 0.2 }}
        >
          <div className="card-body">
            <div className="flex items-center justify-between gap-3 flex-wrap">
              <div className="flex items-center gap-2">
                <ShieldAlert size={20} className="text-warning" />
                <h2 className="card-title text-base">Autonomous Monitor</h2>
                <span className="badge badge-sm badge-warning">{interventions.length} today</span>
              </div>
              <button
                onClick={triggerScan}
                disabled={scanning}
                className="btn btn-sm btn-outline btn-warning"
              >
                {scanning
                  ? <><span className="loading loading-spinner loading-xs" /> Scanning...</>
                  : <><RefreshCw size={14} /> Trigger Scan</>
                }
              </button>
            </div>

            {scanResult && (
              <div className="alert alert-success py-2 text-sm mt-2">
                Scan complete — {scanResult.scannedStudents} students scanned,{' '}
                {scanResult.interventionsSent} interventions sent.
              </div>
            )}

            {interventions.length === 0 ? (
              <p className="text-sm text-base-content/50 mt-2">No interventions sent today.</p>
            ) : (
              <div className="space-y-2 mt-2 max-h-72 overflow-y-auto">
                {interventions.map(i => <InterventionCard key={i.id} item={i} />)}
              </div>
            )}
          </div>
        </motion.div>
      )}

      {/* ── Quick Links ───────────────────────────────────────────────────── */}
      <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
        {[
          { href: '/courses',     label: 'Browse Courses',  desc: 'View all available courses',      color: 'btn-primary' },
          { href: '/grades',      label: 'My Grades',       desc: 'Check your academic performance', color: 'btn-success' },
          { href: '/assignments', label: 'Assignments',     desc: 'Upcoming and past assignments',   color: 'btn-warning' },
          { href: '/timetable',   label: 'Class Schedule',  desc: 'Your weekly timetable',           color: 'btn-info' },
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
