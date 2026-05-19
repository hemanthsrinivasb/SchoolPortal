import { useState } from 'react';
import { motion } from 'framer-motion';
import { TrendingUp, AlertTriangle, RefreshCw, ChevronUp, ChevronDown, Minus } from 'lucide-react';
import api from '../api/apiClient';
import { useAuthStore } from '../store/authStore';
import toast from 'react-hot-toast';

interface GpaPrediction {
  predictedGpa: number;
  confidence: number;
  riskLevel: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
  attendancePct: number;
  avgGradePct: number;
  fullReport: string;
}

interface SubjectRisk {
  courseId: string;
  course: string;
  avgScore: number;
  trend: 'IMPROVING' | 'DECLINING' | 'STABLE';
  urgency: 'LOW' | 'MEDIUM' | 'HIGH';
  examCount: number;
}

interface AtRiskStudent {
  studentId: number;
  name: string;
  email: string;
  avgGrade: number;
  attendance: number;
  riskScore: number;
  primaryReason: string;
}

const riskBadge = (level: string) => {
  const map: Record<string, string> = {
    LOW:      'badge-success',
    MEDIUM:   'badge-warning',
    HIGH:     'badge-error',
    CRITICAL: 'badge-error',
  };
  return `badge ${map[level] ?? 'badge-neutral'}`;
};

const urgencyColor = (u: string) =>
  u === 'HIGH' ? 'text-error' : u === 'MEDIUM' ? 'text-warning' : 'text-success';

const TrendIcon = ({ trend }: { trend: string }) => {
  if (trend === 'IMPROVING') return <ChevronUp size={16} className="text-success" />;
  if (trend === 'DECLINING') return <ChevronDown size={16} className="text-error" />;
  return <Minus size={16} className="text-base-content/40" />;
};

export default function Predictions() {
  const isAdmin = useAuthStore(s => s.isAdmin());

  const [gpa, setGpa]             = useState<GpaPrediction | null>(null);
  const [risks, setRisks]         = useState<SubjectRisk[]>([]);
  const [atRisk, setAtRisk]       = useState<AtRiskStudent[]>([]);
  const [loading, setLoading]     = useState(false);
  const [adminLoading, setAdminLoading] = useState(false);
  const [showReport, setShowReport] = useState(false);
  const [riskFilter, setRiskFilter] = useState<number>(0);

  const loadMyPredictions = async () => {
    setLoading(true);
    try {
      const [gpaRes, risksRes] = await Promise.all([
        api.get('/predictions/my-gpa'),
        api.get('/predictions/my-risks'),
      ]);
      setGpa(gpaRes.data);
      setRisks(risksRes.data);
    } catch { toast.error('Failed to load predictions'); }
    finally { setLoading(false); }
  };

  const loadAtRisk = async () => {
    setAdminLoading(true);
    try {
      const res = await api.get('/predictions/at-risk-students');
      setAtRisk(res.data);
    } catch { toast.error('Failed to load at-risk students'); }
    finally { setAdminLoading(false); }
  };

  const filteredAtRisk = atRisk.filter(s => s.riskScore >= riskFilter);

  return (
    <div className="max-w-4xl mx-auto px-4 py-10">
      <motion.div initial={{ opacity: 0, y: 20 }} animate={{ opacity: 1, y: 0 }} className="mb-8">
        <h1 className="text-3xl font-bold flex items-center gap-3">
          <TrendingUp className="text-primary" size={32} /> AI Insights
        </h1>
        <p className="text-base-content/50 mt-1">AI-powered academic performance prediction and at-risk detection.</p>
      </motion.div>

      {/* ── Student View ── */}
      {!isAdmin && (
        <div className="space-y-5">
          <div className="flex justify-end">
            <button className="btn btn-primary gap-2" onClick={loadMyPredictions} disabled={loading}>
              {loading ? <span className="loading loading-spinner loading-sm" /> : <RefreshCw size={16} />}
              {loading ? 'Analysing…' : 'Refresh Predictions'}
            </button>
          </div>

          {!gpa && !loading && (
            <div className="card bg-base-100 shadow-md text-center py-16">
              <p className="text-base-content/40">Click "Refresh Predictions" to generate your AI report.</p>
            </div>
          )}

          {gpa && (
            <motion.div initial={{ opacity: 0, y: 16 }} animate={{ opacity: 1, y: 0 }} className="space-y-4">
              {/* GPA Prediction card */}
              <div className="card bg-base-100 shadow-md">
                <div className="card-body">
                  <div className="flex items-start justify-between flex-wrap gap-4">
                    <div>
                      <p className="text-sm text-base-content/50 mb-1">Predicted GPA</p>
                      <p className="text-5xl font-bold text-primary">{gpa.predictedGpa.toFixed(1)}</p>
                      <p className="text-xs text-base-content/40 mt-1">out of 10.0</p>
                    </div>
                    <div className="flex flex-col items-end gap-2">
                      <span className={riskBadge(gpa.riskLevel)}>{gpa.riskLevel} RISK</span>
                      <div className="text-right">
                        <p className="text-xs text-base-content/50">Confidence</p>
                        <progress className="progress progress-primary w-24 h-2" value={gpa.confidence} max={100} />
                        <p className="text-xs font-semibold">{gpa.confidence}%</p>
                      </div>
                    </div>
                  </div>

                  <div className="divider my-2" />

                  <div className="grid grid-cols-2 gap-4 text-sm">
                    <div>
                      <p className="text-base-content/50">Avg Grade</p>
                      <p className="font-bold text-lg">{gpa.avgGradePct}%</p>
                    </div>
                    <div>
                      <p className="text-base-content/50">Attendance</p>
                      <p className={`font-bold text-lg ${gpa.attendancePct < 75 ? 'text-error' : 'text-success'}`}>
                        {gpa.attendancePct}%
                      </p>
                    </div>
                  </div>

                  {gpa.fullReport && (
                    <>
                      <button className="btn btn-ghost btn-xs mt-2 self-start"
                        onClick={() => setShowReport(v => !v)}>
                        {showReport ? 'Hide' : 'Show'} Full AI Report
                      </button>
                      {showReport && (
                        <pre className="bg-base-200 rounded-lg p-3 text-xs whitespace-pre-wrap mt-2 font-sans">
                          {gpa.fullReport}
                        </pre>
                      )}
                    </>
                  )}
                </div>
              </div>

              {/* Subject Risks */}
              {risks.length > 0 && (
                <div>
                  <h2 className="font-bold mb-3">Subject Risk Analysis</h2>
                  <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                    {risks.map(r => (
                      <motion.div key={r.courseId} initial={{ opacity: 0 }} animate={{ opacity: 1 }}
                        className="card bg-base-100 shadow-sm border border-base-200">
                        <div className="card-body p-4">
                          <div className="flex items-start justify-between">
                            <div>
                              <p className="font-semibold text-sm">{r.course}</p>
                              <p className="text-2xl font-bold mt-1">{r.avgScore}%</p>
                              <p className="text-xs text-base-content/40">{r.examCount} exam(s)</p>
                            </div>
                            <div className="flex flex-col items-end gap-1">
                              <div className="flex items-center gap-1">
                                <TrendIcon trend={r.trend} />
                                <span className="text-xs text-base-content/50">{r.trend}</span>
                              </div>
                              <span className={`text-xs font-bold ${urgencyColor(r.urgency)}`}>
                                {r.urgency} URGENCY
                              </span>
                            </div>
                          </div>
                        </div>
                      </motion.div>
                    ))}
                  </div>
                </div>
              )}
            </motion.div>
          )}
        </div>
      )}

      {/* ── Admin View ── */}
      {isAdmin && (
        <div className="space-y-5">
          <div className="flex items-center justify-between flex-wrap gap-3">
            <h2 className="font-bold text-xl flex items-center gap-2">
              <AlertTriangle size={20} className="text-warning" /> At-Risk Students Monitor
            </h2>
            <button className="btn btn-warning gap-2" onClick={loadAtRisk} disabled={adminLoading}>
              {adminLoading ? <span className="loading loading-spinner loading-sm" /> : <RefreshCw size={16} />}
              {adminLoading ? 'Scanning…' : 'Scan All Students'}
            </button>
          </div>

          {atRisk.length > 0 && (
            <>
              <div className="flex gap-2 flex-wrap">
                {[0, 30, 60, 80].map(threshold => (
                  <button key={threshold}
                    onClick={() => setRiskFilter(threshold)}
                    className={`btn btn-xs ${riskFilter === threshold ? 'btn-primary' : 'btn-ghost border border-base-300'}`}>
                    {threshold === 0 ? 'All' : threshold === 30 ? 'Medium+' : threshold === 60 ? 'High+' : 'Critical'}
                  </button>
                ))}
                <span className="badge badge-neutral ml-auto">{filteredAtRisk.length} students</span>
              </div>

              <div className="overflow-x-auto rounded-xl shadow-sm border border-base-200">
                <table className="table table-sm">
                  <thead>
                    <tr>
                      <th>Student</th>
                      <th>Avg Grade</th>
                      <th>Attendance</th>
                      <th>Risk Score</th>
                      <th>Reason</th>
                    </tr>
                  </thead>
                  <tbody>
                    {filteredAtRisk.map(s => (
                      <tr key={s.studentId}>
                        <td>
                          <p className="font-medium text-sm">{s.name}</p>
                          <p className="text-xs text-base-content/40">{s.email}</p>
                        </td>
                        <td>
                          <span className={`font-bold ${s.avgGrade < 60 ? 'text-error' : 'text-warning'}`}>
                            {s.avgGrade}%
                          </span>
                        </td>
                        <td>
                          <span className={`font-bold ${s.attendance < 75 ? 'text-error' : 'text-success'}`}>
                            {s.attendance}%
                          </span>
                        </td>
                        <td>
                          <div className="flex items-center gap-2">
                            <progress className={`progress w-16 h-1.5 ${s.riskScore >= 80 ? 'progress-error' : s.riskScore >= 50 ? 'progress-warning' : 'progress-info'}`}
                              value={s.riskScore} max={100} />
                            <span className="text-xs font-bold">{s.riskScore}</span>
                          </div>
                        </td>
                        <td><span className="text-xs">{s.primaryReason}</span></td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </>
          )}

          {!adminLoading && atRisk.length === 0 && (
            <div className="card bg-base-100 shadow-md text-center py-16">
              <p className="text-base-content/40">Click "Scan All Students" to detect at-risk students.</p>
            </div>
          )}
        </div>
      )}
    </div>
  );
}
