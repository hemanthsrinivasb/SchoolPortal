import { useState } from 'react';
import { motion, AnimatePresence } from 'framer-motion';
import { AlertOctagon, RefreshCw, CheckCircle, ChevronDown, ChevronUp } from 'lucide-react';
import api from '../api/apiClient';
import { useAuthStore } from '../store/authStore';
import { Navigate } from 'react-router-dom';

interface AnomalyReport {
  id: number; anomalyType: string; subjectEntity: string;
  description: string; severity: string; aiExplanation: string;
  resolved: boolean; createdAt: string;
}

const SEVERITY_COLORS: Record<string, string> = {
  HIGH: 'badge-error', MEDIUM: 'badge-warning', LOW: 'badge-info'
};
const SEVERITY_ROW: Record<string, string> = {
  HIGH: 'border-l-4 border-error', MEDIUM: 'border-l-4 border-warning', LOW: 'border-l-4 border-info'
};
const TYPE_LABELS: Record<string, string> = {
  GRADE_DROP: 'Grade Drop', ATTENDANCE_FRAUD: 'Attendance Fraud',
  GRADING_OUTLIER: 'Grading Outlier', EXAM_SIMILARITY: 'Exam Similarity'
};

const FILTERS = ['ALL', 'HIGH', 'MEDIUM', 'LOW'] as const;

function ReportCard({ report, onResolve }: { report: AnomalyReport; onResolve: (id: number) => void }) {
  const [expanded, setExpanded] = useState(false);
  const [resolving, setResolving] = useState(false);

  const handleResolve = async () => {
    setResolving(true);
    try {
      await api.patch(`/anomalies/reports/${report.id}/resolve`);
      onResolve(report.id);
    } finally {
      setResolving(false);
    }
  };

  return (
    <div className={`card bg-base-100 shadow-sm ${SEVERITY_ROW[report.severity] ?? ''}`}>
      <div className="card-body p-4">
        <div className="flex items-start justify-between gap-2 flex-wrap">
          <div className="flex-1">
            <div className="flex items-center gap-2 flex-wrap mb-1">
              <span className={`badge badge-sm ${SEVERITY_COLORS[report.severity] ?? 'badge-ghost'}`}>
                {report.severity}
              </span>
              <span className="badge badge-sm badge-outline">
                {TYPE_LABELS[report.anomalyType] ?? report.anomalyType}
              </span>
              <span className="text-xs text-base-content/40">{report.subjectEntity}</span>
            </div>
            <p className="text-sm font-medium">{report.description}</p>
            <p className="text-xs text-base-content/40 mt-0.5">
              {new Date(report.createdAt).toLocaleString()}
            </p>
          </div>
          <div className="flex items-center gap-2 flex-shrink-0">
            <button onClick={() => setExpanded(e => !e)} className="btn btn-ghost btn-xs">
              {expanded ? <ChevronUp size={14} /> : <ChevronDown size={14} />}
            </button>
            <button
              onClick={handleResolve}
              disabled={resolving}
              className="btn btn-xs btn-success btn-outline"
            >
              {resolving
                ? <span className="loading loading-spinner loading-xs" />
                : <><CheckCircle size={12} /> Resolve</>
              }
            </button>
          </div>
        </div>

        <AnimatePresence>
          {expanded && report.aiExplanation && (
            <motion.div
              initial={{ opacity: 0, height: 0 }} animate={{ opacity: 1, height: 'auto' }}
              exit={{ opacity: 0, height: 0 }} className="mt-3"
            >
              <div className="bg-base-200 rounded-lg p-3">
                <p className="text-xs font-semibold text-base-content/60 mb-1">AI Explanation</p>
                <p className="text-xs leading-relaxed">{report.aiExplanation}</p>
              </div>
            </motion.div>
          )}
        </AnimatePresence>
      </div>
    </div>
  );
}

export default function AnomalyDashboard() {
  const { isAdmin } = useAuthStore();
  if (!isAdmin()) return <Navigate to="/dashboard" replace />;

  const [reports, setReports]       = useState<AnomalyReport[]>([]);
  const [scanning, setScanning]     = useState(false);
  const [loading, setLoading]       = useState(false);
  const [scanResult, setScanResult] = useState<Record<string, number> | null>(null);
  const [filter, setFilter]         = useState<'ALL' | 'HIGH' | 'MEDIUM' | 'LOW'>('ALL');

  const loadReports = async (sev: string = 'ALL') => {
    setLoading(true);
    try {
      const params = sev !== 'ALL' ? `?severity=${sev}` : '';
      const r = await api.get(`/anomalies/reports${params}`);
      setReports(r.data);
    } finally {
      setLoading(false);
    }
  };

  const triggerScan = async () => {
    setScanning(true);
    setScanResult(null);
    try {
      const r = await api.post('/anomalies/scan');
      setScanResult(r.data);
      loadReports(filter);
    } finally {
      setScanning(false);
    }
  };

  const handleFilterChange = (f: typeof filter) => {
    setFilter(f);
    loadReports(f);
  };

  const removeReport = (id: number) => {
    setReports(prev => prev.filter(r => r.id !== id));
  };

  const counts = {
    HIGH:   reports.filter(r => r.severity === 'HIGH').length,
    MEDIUM: reports.filter(r => r.severity === 'MEDIUM').length,
    LOW:    reports.filter(r => r.severity === 'LOW').length,
  };

  return (
    <div>
      {/* Header */}
      <div className="flex items-center justify-between mb-6 flex-wrap gap-3">
        <div>
          <h1 className="text-2xl font-bold flex items-center gap-2">
            <AlertOctagon size={22} className="text-error" /> Anomaly Detection
          </h1>
          <p className="text-sm text-base-content/50 mt-0.5">
            AI-powered detection of grade drops, attendance fraud, and grading outliers
          </p>
        </div>
        <button onClick={triggerScan} disabled={scanning} className="btn btn-error btn-sm">
          {scanning
            ? <><span className="loading loading-spinner loading-xs" /> Scanning...</>
            : <><RefreshCw size={14} /> Run Full Scan</>
          }
        </button>
      </div>

      {scanResult && (
        <div className="alert alert-info mb-4 text-sm flex-wrap gap-2">
          <AlertOctagon size={16} />
          <span>
            Scan complete — {scanResult.gradeDrops} grade drops, {scanResult.attendanceFlags} attendance flags,{' '}
            {scanResult.gradingOutliers} grading outliers detected.
          </span>
        </div>
      )}

      {/* Summary stat cards */}
      {reports.length > 0 && (
        <div className="grid grid-cols-3 gap-3 mb-5">
          {(['HIGH', 'MEDIUM', 'LOW'] as const).map(lvl => (
            <div key={lvl} className="card bg-base-100 shadow-sm p-4 text-center">
              <p className="text-2xl font-bold">{counts[lvl]}</p>
              <span className={`badge badge-sm ${SEVERITY_COLORS[lvl]} mt-1`}>{lvl}</span>
            </div>
          ))}
        </div>
      )}

      {/* Filters + Load */}
      <div className="flex items-center gap-2 mb-4 flex-wrap">
        {FILTERS.map(f => (
          <button
            key={f}
            onClick={() => handleFilterChange(f as typeof filter)}
            className={`btn btn-sm ${filter === f ? 'btn-neutral' : 'btn-outline'}`}
          >
            {f}
          </button>
        ))}
        {reports.length === 0 && !loading && (
          <button onClick={() => loadReports(filter)} className="btn btn-sm btn-outline ml-auto">
            Load Reports
          </button>
        )}
      </div>

      {/* Reports list */}
      {loading ? (
        <div className="flex justify-center py-12">
          <span className="loading loading-spinner loading-lg text-primary" />
        </div>
      ) : reports.length === 0 ? (
        <div className="card bg-base-100 shadow-sm p-8 text-center">
          <AlertOctagon size={40} className="text-base-content/20 mx-auto mb-3" />
          <p className="text-base-content/50">No unresolved anomalies. Run a scan or adjust the filter.</p>
        </div>
      ) : (
        <motion.div
          className="space-y-3"
          initial="hidden" animate="show"
          variants={{ hidden: {}, show: { transition: { staggerChildren: 0.05 } } }}
        >
          {reports.map(r => (
            <motion.div
              key={r.id}
              variants={{ hidden: { opacity: 0, x: -10 }, show: { opacity: 1, x: 0 } }}
            >
              <ReportCard report={r} onResolve={removeReport} />
            </motion.div>
          ))}
        </motion.div>
      )}
    </div>
  );
}
