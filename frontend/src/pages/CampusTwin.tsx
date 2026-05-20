import { useState } from 'react';
import { motion } from 'framer-motion';
import {
  LineChart, Line, XAxis, YAxis, CartesianGrid, Tooltip, ResponsiveContainer,
  BarChart, Bar, Cell
} from 'recharts';
import { Activity, RefreshCw, Users, BarChart2, Cpu } from 'lucide-react';
import api from '../api/apiClient';
import { useAuthStore } from '../store/authStore';
import { Navigate } from 'react-router-dom';

interface AttendanceForecast  { week: number; predictedAttendancePct: number; confidenceInterval: number; }
interface DropoutRisk          { studentId: number; studentName: string; email: string; riskLevel: string; keyIndicators: string; avgGrade: number; attendance: number; }
interface FacultyLoad          { facultyName: string; currentHours: number; projectedHours: number; maxHours: number; isOverloaded: boolean; utilization: number; }

const RISK_COLORS: Record<string, string> = {
  HIGH: 'badge-error', MEDIUM: 'badge-warning', LOW: 'badge-info', NONE: 'badge-success'
};
const RISK_ROW: Record<string, string> = {
  HIGH: 'bg-error/10', MEDIUM: 'bg-warning/10', LOW: 'bg-info/10', NONE: ''
};

const fade = { hidden: { opacity: 0, y: 14 }, show: { opacity: 1, y: 0 } };
const stagger = { hidden: {}, show: { transition: { staggerChildren: 0.1 } } };

export default function CampusTwin() {
  const { isAdmin } = useAuthStore();
  if (!isAdmin()) return <Navigate to="/dashboard" replace />;

  const [loading, setLoading]                   = useState(false);
  const [attendance, setAttendance]             = useState<AttendanceForecast[]>([]);
  const [dropout, setDropout]                   = useState<DropoutRisk[]>([]);
  const [faculty, setFaculty]                   = useState<FacultyLoad[]>([]);
  const [generatedAt, setGeneratedAt]           = useState('');

  const loadDashboard = async () => {
    setLoading(true);
    try {
      const r = await api.get('/campus-twin/dashboard');
      setAttendance(r.data.attendanceForecast ?? []);
      setDropout(r.data.dropoutRisk ?? []);
      setFaculty(r.data.facultyLoad ?? []);
      setGeneratedAt(r.data.generatedAt ?? '');
    } catch {
      /* silently handled */
    } finally {
      setLoading(false);
    }
  };

  return (
    <div>
      {/* Header */}
      <div className="flex items-center justify-between mb-6 flex-wrap gap-3">
        <div>
          <h1 className="text-2xl font-bold flex items-center gap-2">
            <Cpu size={22} className="text-primary" /> Campus Digital Twin
          </h1>
          <p className="text-sm text-base-content/50 mt-0.5">
            AI forecasts for attendance, dropout risk, and faculty load
            {generatedAt && ` · Generated ${new Date(generatedAt).toLocaleTimeString()}`}
          </p>
        </div>
        <button onClick={loadDashboard} disabled={loading} className="btn btn-primary btn-sm">
          {loading
            ? <><span className="loading loading-spinner loading-xs" /> Forecasting...</>
            : <><RefreshCw size={14} /> Refresh All Forecasts</>
          }
        </button>
      </div>

      {!attendance.length && !dropout.length && !faculty.length && !loading && (
        <div className="card bg-base-100 shadow-md p-8 text-center">
          <Cpu size={40} className="text-base-content/20 mx-auto mb-3" />
          <p className="text-base-content/50">Click "Refresh All Forecasts" to generate the campus digital twin.</p>
        </div>
      )}

      <motion.div variants={stagger} initial="hidden" animate="show" className="space-y-6">

        {/* ── Attendance Forecast ─────────────────────────────────────────── */}
        {attendance.length > 0 && (
          <motion.div variants={fade} className="card bg-base-100 shadow-md">
            <div className="card-body">
              <h2 className="card-title text-base flex items-center gap-2">
                <Activity size={18} className="text-primary" /> Attendance Forecast
              </h2>
              <ResponsiveContainer width="100%" height={220}>
                <LineChart data={attendance} margin={{ top: 5, right: 20, left: 0, bottom: 5 }}>
                  <CartesianGrid strokeDasharray="3 3" className="stroke-base-300" />
                  <XAxis dataKey="week" tickFormatter={w => `Week ${w}`} tick={{ fontSize: 12 }} />
                  <YAxis domain={[60, 100]} tickFormatter={v => `${v}%`} tick={{ fontSize: 12 }} />
                  <Tooltip formatter={(v: number) => [`${v}%`, 'Predicted Attendance']} />
                  <Line
                    type="monotone" dataKey="predictedAttendancePct"
                    stroke="hsl(var(--p))" strokeWidth={2} dot={{ r: 5 }}
                  />
                </LineChart>
              </ResponsiveContainer>
              <div className="flex gap-4 mt-2 flex-wrap">
                {attendance.map(a => (
                  <div key={a.week} className="text-center">
                    <p className="text-lg font-bold text-primary">{a.predictedAttendancePct}%</p>
                    <p className="text-xs text-base-content/50">Week {a.week}</p>
                    <p className="text-xs text-base-content/40">±{a.confidenceInterval}%</p>
                  </div>
                ))}
              </div>
            </div>
          </motion.div>
        )}

        {/* ── Dropout Risk Monitor ────────────────────────────────────────── */}
        {dropout.length > 0 && (
          <motion.div variants={fade} className="card bg-base-100 shadow-md">
            <div className="card-body">
              <h2 className="card-title text-base flex items-center gap-2">
                <Users size={18} className="text-warning" /> Dropout Risk Monitor
              </h2>
              <div className="flex gap-3 mb-3 flex-wrap">
                {['HIGH', 'MEDIUM', 'LOW', 'NONE'].map(lvl => (
                  <div key={lvl} className="text-center">
                    <p className="text-xl font-bold">{dropout.filter(d => d.riskLevel === lvl).length}</p>
                    <span className={`badge badge-sm ${RISK_COLORS[lvl]}`}>{lvl}</span>
                  </div>
                ))}
              </div>
              <div className="overflow-x-auto">
                <table className="table table-sm">
                  <thead>
                    <tr>
                      <th>Student</th><th>Risk</th><th>Avg Grade</th><th>Attendance</th><th>Indicators</th>
                    </tr>
                  </thead>
                  <tbody>
                    {dropout.map(d => (
                      <tr key={d.studentId} className={RISK_ROW[d.riskLevel]}>
                        <td>
                          <p className="font-medium text-sm">{d.studentName}</p>
                          <p className="text-xs text-base-content/40">{d.email}</p>
                        </td>
                        <td><span className={`badge badge-sm ${RISK_COLORS[d.riskLevel]}`}>{d.riskLevel}</span></td>
                        <td>{d.avgGrade}%</td>
                        <td>{d.attendance}%</td>
                        <td className="text-xs text-base-content/60 max-w-xs">{d.keyIndicators}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          </motion.div>
        )}

        {/* ── Faculty Load Forecast ───────────────────────────────────────── */}
        {faculty.length > 0 && (
          <motion.div variants={fade} className="card bg-base-100 shadow-md">
            <div className="card-body">
              <h2 className="card-title text-base flex items-center gap-2">
                <BarChart2 size={18} className="text-info" /> Faculty Load Forecast
              </h2>
              <ResponsiveContainer width="100%" height={Math.max(200, faculty.length * 36)}>
                <BarChart
                  data={faculty} layout="vertical"
                  margin={{ top: 5, right: 30, left: 80, bottom: 5 }}
                >
                  <CartesianGrid strokeDasharray="3 3" className="stroke-base-300" />
                  <XAxis type="number" tickFormatter={v => `${v}h`} tick={{ fontSize: 11 }} />
                  <YAxis type="category" dataKey="facultyName" tick={{ fontSize: 11 }} width={80} />
                  <Tooltip formatter={(v: number) => [`${v} hrs/week`]} />
                  <Bar dataKey="currentHours" radius={[0, 4, 4, 0]}>
                    {faculty.map((f, i) => (
                      <Cell key={i} fill={f.isOverloaded ? '#ef4444' : 'hsl(var(--p))'} />
                    ))}
                  </Bar>
                </BarChart>
              </ResponsiveContainer>
              <div className="mt-3 flex flex-wrap gap-2">
                {faculty.filter(f => f.isOverloaded).map(f => (
                  <div key={f.facultyName} className="alert alert-error py-1 text-xs flex gap-1">
                    <span>⚠ {f.facultyName}: {f.projectedHours}h projected (max {f.maxHours}h)</span>
                  </div>
                ))}
                {!faculty.some(f => f.isOverloaded) && (
                  <p className="text-sm text-success">All faculty within load limits.</p>
                )}
              </div>
            </div>
          </motion.div>
        )}

      </motion.div>
    </div>
  );
}
