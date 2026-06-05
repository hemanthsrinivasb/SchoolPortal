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
  COMBINED:           'bg-rose-500/20 text-rose-300 border border-rose-500/30',
  FAILING_GRADE:      'bg-amber-500/20 text-amber-300 border border-amber-500/30',
  LOW_ATTENDANCE:     'bg-cyan-500/20 text-cyan-300 border border-cyan-500/30',
  MISSING_ASSIGNMENTS:'bg-pink-500/20 text-pink-300 border border-pink-500/30',
};

function StatCard({ label, value, icon: Icon, color }: { label: string; value: number; icon: any; color: string }) {
  return (
    <motion.div variants={card} className="glass-card p-5 rounded-2xl flex items-center gap-4 border border-white/5">
      <div className={`p-3 rounded-xl bg-gradient-to-tr ${color} text-white shadow-lg`}>
        <Icon size={22} />
      </div>
      <div>
        <p className="text-2xl font-extrabold tracking-tight text-white font-display">{value}</p>
        <p className="text-xs font-medium text-gray-400">{label}</p>
      </div>
    </motion.div>
  );
}

function InterventionCard({ item }: { item: Intervention }) {
  const [expanded, setExpanded] = useState(false);
  return (
    <div className="bg-white/5 border border-white/5 rounded-xl p-4 transition-all hover:bg-white/10">
      <div className="flex items-start justify-between gap-2">
        <div className="flex-1">
          <div className="flex items-center gap-2 flex-wrap">
            <span className="font-semibold text-sm text-gray-200">{item.studentName}</span>
            <span className={`px-2 py-0.5 rounded text-[10px] font-semibold uppercase tracking-wider ${INTERVENTION_COLORS[item.interventionType] ?? 'bg-white/10 text-gray-300'}`}>
              {item.interventionType.replace('_', ' ')}
            </span>
            <span className="text-[10px] text-gray-400 bg-white/5 border border-white/5 px-2 py-0.5 rounded uppercase tracking-wider">{item.status}</span>
          </div>
          <p className="text-xs text-gray-400 mt-1">{item.triggerReason}</p>
        </div>
        <button onClick={() => setExpanded(e => !e)} className="p-1 rounded-md hover:bg-white/10 transition-colors text-gray-400 hover:text-white">
          {expanded ? <ChevronUp size={14} /> : <ChevronDown size={14} />}
        </button>
      </div>
      <AnimatePresence>
        {expanded && (
          <motion.div
            initial={{ opacity: 0, height: 0 }} animate={{ opacity: 1, height: 'auto' }}
            exit={{ opacity: 0, height: 0 }} className="mt-3 overflow-hidden"
          >
            <p className="text-xs bg-[#08090c]/40 border border-white/5 text-gray-300 rounded-lg p-3 leading-relaxed">{item.aiMessage}</p>
            <p className="text-[10px] text-gray-500 mt-1.5">
              Sent: {new Date(item.createdAt).toLocaleString()}
            </p>
          </motion.div>
        )}
      </AnimatePresence>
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
    <div className="space-y-6">
      <div>
        <h1 className="text-3xl font-extrabold tracking-tight bg-gradient-to-r from-[#8b5cf6] to-[#06b6d4] bg-clip-text text-transparent font-display mb-1">
          Welcome back, {name}!
        </h1>
        <p className="text-sm text-gray-400">Here's your academic hub overview.</p>
      </div>

      {isAdmin() && stats && (
        <motion.div
          className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4"
          variants={container} initial="hidden" animate="show"
        >
          <StatCard label="Total Students"   value={stats.totalStudents}       icon={Users}       color="from-[#8b5cf6] to-[#7c3aed]" />
          <StatCard label="Open Messages"    value={stats.openContactMessages} icon={Bell}        color="from-[#f59e0b] to-[#d97706]" />
          <StatCard label="Courses"          value={stats.totalCourses}        icon={BookOpen}    color="from-[#10b981] to-[#059669]" />
          <StatCard label="Holidays"         value={stats.totalHolidays}       icon={CheckCircle} color="from-[#3b82f6] to-[#2563eb]" />
        </motion.div>
      )}

      {unread > 0 && (
        <div className="flex items-center gap-3 px-4 py-3 rounded-xl bg-gradient-to-r from-[#06b6d4]/10 to-transparent border border-[#06b6d4]/20 text-cyan-200">
          <Bell size={18} className="text-cyan-400 animate-pulse" />
          <span className="text-xs">You have <strong className="font-semibold">{unread}</strong> unread notification{unread > 1 ? 's' : ''}.</span>
          <a href="/notifications" className="text-xs font-semibold text-cyan-400 hover:underline ml-auto">View all →</a>
        </div>
      )}

      {/* ── Autonomous Monitor (admin only) ───────────────────────────────── */}
      {isAdmin() && (
        <motion.div
          className="glass-card p-6 rounded-2xl border border-white/5"
          initial={{ opacity: 0, y: 12 }} animate={{ opacity: 1, y: 0 }} transition={{ delay: 0.2 }}
        >
          <div className="space-y-4">
            <div className="flex items-center justify-between gap-3 flex-wrap">
              <div className="flex items-center gap-2.5">
                <ShieldAlert size={20} className="text-amber-400 animate-pulse" />
                <h2 className="text-lg font-bold text-white font-display">Autonomous Monitor</h2>
                <span className="text-xs px-2.5 py-0.5 rounded-full bg-amber-500/10 border border-amber-500/20 text-amber-300 font-semibold">{interventions.length} today</span>
              </div>
              <button
                onClick={triggerScan}
                disabled={scanning}
                className="flex items-center gap-2 px-3 py-1.5 rounded-lg bg-amber-500/10 hover:bg-amber-500/20 text-amber-300 border border-amber-500/30 text-xs font-semibold disabled:opacity-50 cursor-pointer transition-all"
              >
                {scanning
                  ? <><span className="w-3 h-3 border-2 border-amber-300 border-t-transparent rounded-full animate-spin" /> Scanning...</>
                  : <><RefreshCw size={12} /> Trigger Scan</>
                }
              </button>
            </div>

            {scanResult && (
              <div className="px-4 py-2.5 rounded-lg bg-emerald-500/10 border border-emerald-500/20 text-emerald-300 text-xs font-medium">
                Scan complete — {scanResult.scannedStudents} students scanned,{' '}
                {scanResult.interventionsSent} interventions sent.
              </div>
            )}

            {interventions.length === 0 ? (
              <p className="text-xs text-gray-500">No autonomous interventions triggered today.</p>
            ) : (
              <div className="space-y-2 max-h-72 overflow-y-auto pr-1">
                {interventions.map(i => <InterventionCard key={i.id} item={i} />)}
              </div>
            )}
          </div>
        </motion.div>
      )}

      {/* ── Quick Links ───────────────────────────────────────────────────── */}
      <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
        {[
          { href: '/courses',     label: 'Browse Courses',  desc: 'Explore curriculum paths and fee lists',      color: 'from-[#8b5cf6] to-[#7c3aed]' },
          { href: '/grades',      label: 'My Grades',       desc: 'Track assignments, exam marks, and GPA',      color: 'from-[#10b981] to-[#059669]' },
          { href: '/assignments', label: 'Assignments',     desc: 'View deadlines, tasks, and submission history', color: 'from-[#f59e0b] to-[#d97706]' },
          { href: '/timetable',   label: 'Class Schedule',  desc: 'Check your personalized weekly lecture timeline', color: 'from-[#3b82f6] to-[#2563eb]' },
        ].map(({ href, label, desc, color }) => (
          <a key={href} href={href} className="glass-card p-6 rounded-2xl block group relative overflow-hidden transition-all duration-300 hover:-translate-y-1 border border-white/5">
            <div className="absolute top-0 right-0 w-24 h-24 bg-gradient-to-bl from-white/5 to-transparent rounded-bl-full pointer-events-none" />
            <h3 className="font-bold text-white mb-1 tracking-wide font-display group-hover:text-[#06b6d4] transition-colors">{label}</h3>
            <p className="text-xs text-gray-400 mb-4">{desc}</p>
            <span className={`inline-flex items-center gap-1 text-[11px] font-semibold text-white px-3 py-1.5 rounded-lg bg-gradient-to-r ${color} shadow-sm group-hover:scale-105 transition-all`}>
              Go to {label.split(' ')[0]} →
            </span>
          </a>
        ))}
      </div>
    </div>
  );
}
