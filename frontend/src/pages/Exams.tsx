import { useState, useEffect } from 'react';
import { motion, AnimatePresence } from 'framer-motion';
import { FileText, Sparkles, CheckCircle, AlertTriangle } from 'lucide-react';
import api from '../api/apiClient';
import { useAuthStore } from '../store/authStore';
import toast from 'react-hot-toast';

interface PublishedExam {
  id: number;
  title: string;
  course: string;
  examType: string;
  durationMinutes: number;
  totalMarks: number;
}

interface ExamQuestion {
  id: number;
  questionText: string;
  questionType: 'MCQ' | 'SHORT_ANSWER';
  options: string;
  marks: number;
}

interface Submission {
  id: number;
  exam: string;
  course: string;
  aiScore: number;
  maxScore: number;
  aiFeedback: string;
  submittedAt: string;
}

interface AdminSubmission {
  id: number;
  student: string;
  aiScore: number;
  maxScore: number;
  plagiarismScore: number;
  submittedAt: string;
}

interface GeneratedExam {
  examId: number;
  title: string;
  status: string;
  totalMarks: number;
  questionCount: number;
  questions: { id: number; questionText: string; questionType: string; options: string; correctAnswer: string; marks: number }[];
}

export default function Exams() {
  const isAdmin = useAuthStore(s => s.isAdmin());

  // Student
  const [published, setPublished]   = useState<PublishedExam[]>([]);
  const [taking, setTaking]         = useState<PublishedExam | null>(null);
  const [questions, setQuestions]   = useState<ExamQuestion[]>([]);
  const [answers, setAnswers]       = useState<Record<number, string>>({});
  const [submitted, setSubmitted]   = useState(false);
  const [mySubmissions, setMySubmissions] = useState<Submission[]>([]);

  // Admin
  const [courseId, setCourseId]     = useState('');
  const [examType, setExamType]     = useState('MCQ');
  const [numQuestions, setNum]      = useState(5);
  const [topic, setTopic]           = useState('');
  const [generating, setGenerating] = useState(false);
  const [generated, setGenerated]   = useState<GeneratedExam | null>(null);
  const [publishing, setPublishing] = useState(false);
  const [adminExamId, setAdminExamId] = useState<number | null>(null);
  const [adminSubs, setAdminSubs]   = useState<AdminSubmission[]>([]);
  const [grading, setGrading]       = useState(false);
  const [plagiarismResults, setPlagiarismResults] = useState<{student1:string;student2:string;similarity:number;flag:string}[]>([]);

  useEffect(() => {
    if (!isAdmin) {
      api.get('/exams/published').then(r => setPublished(r.data)).catch(() => {});
      api.get('/exams/my-submissions').then(r => setMySubmissions(r.data)).catch(() => {});
    }
  }, [isAdmin]);

  const startExam = async (exam: PublishedExam) => {
    try {
      const res = await api.get(`/exams/${exam.id}/questions`);
      setQuestions(res.data);
      setAnswers({});
      setTaking(exam);
      setSubmitted(false);
    } catch { toast.error('Could not load exam'); }
  };

  const submitExam = async () => {
    if (!taking) return;
    try {
      const payload = questions.map(q => ({ questionId: q.id, answer: answers[q.id] || '' }));
      await api.post(`/exams/${taking.id}/submit`, { answers: JSON.stringify(payload) });
      setSubmitted(true);
      toast.success('Exam submitted!');
      const res = await api.get('/exams/my-submissions');
      setMySubmissions(res.data);
    } catch (e: any) {
      toast.error(e?.response?.data?.error || 'Submission failed');
    }
  };

  const generateExam = async () => {
    if (!courseId || !topic) { toast.error('Fill in course ID and topic'); return; }
    setGenerating(true);
    setGenerated(null);
    try {
      const res = await api.post('/exams/generate', { courseId: parseInt(courseId), type: examType, numQuestions, topic });
      setGenerated(res.data);
      toast.success('Exam generated!');
    } catch { toast.error('Generation failed'); }
    finally { setGenerating(false); }
  };

  const publishExam = async () => {
    if (!generated) return;
    setPublishing(true);
    try {
      await api.patch(`/exams/${generated.examId}/publish`);
      setGenerated(prev => prev ? { ...prev, status: 'PUBLISHED' } : null);
      toast.success('Exam published!');
    } catch { toast.error('Publish failed'); }
    finally { setPublishing(false); }
  };

  const loadSubmissions = async (examId: number) => {
    setAdminExamId(examId);
    try {
      const res = await api.get(`/exams/${examId}/submissions`);
      setAdminSubs(res.data);
    } catch { toast.error('Could not load submissions'); }
  };

  const gradeAll = async () => {
    if (!adminExamId) return;
    setGrading(true);
    try {
      await api.post(`/exams/${adminExamId}/grade-all`);
      toast.success('AI grading complete!');
      await loadSubmissions(adminExamId);
    } catch { toast.error('Grading failed'); }
    finally { setGrading(false); }
  };

  const detectPlagiarism = async () => {
    if (!adminExamId) return;
    try {
      const res = await api.post(`/exams/${adminExamId}/plagiarism`);
      setPlagiarismResults(res.data);
      if (res.data.length === 0) toast.success('No plagiarism detected');
      else toast.error(`${res.data.length} suspicious pair(s) found`);
    } catch { toast.error('Plagiarism check failed'); }
  };

  const parseOptions = (optStr: string): string[] => {
    try { return JSON.parse(optStr); } catch { return []; }
  };

  // ── Student View ──────────────────────────────────────────────────────
  if (!isAdmin) {
    return (
      <div className="max-w-4xl mx-auto px-4 py-10">
        <motion.div initial={{ opacity: 0, y: 20 }} animate={{ opacity: 1, y: 0 }} className="mb-8">
          <h1 className="text-3xl font-bold flex items-center gap-3">
            <FileText className="text-primary" size={32} /> Exams
          </h1>
        </motion.div>

        <AnimatePresence mode="wait">
          {/* Taking an exam */}
          {taking && !submitted && (
            <motion.div key="taking" initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }}
              className="space-y-4">
              <div className="flex items-center justify-between">
                <h2 className="font-bold text-lg">{taking.title}</h2>
                <button className="btn btn-ghost btn-sm" onClick={() => setTaking(null)}>← Back</button>
              </div>
              {questions.map((q, i) => (
                <motion.div key={q.id} initial={{ opacity: 0, y: 12 }} animate={{ opacity: 1, y: 0 }}
                  transition={{ delay: i * 0.04 }} className="card bg-base-100 shadow-sm border border-base-200">
                  <div className="card-body p-4">
                    <p className="font-medium text-sm mb-3">
                      <span className="badge badge-primary badge-sm mr-2">Q{i + 1}</span>
                      {q.questionText}
                    </p>
                    {q.questionType === 'MCQ' ? (
                      <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                        {parseOptions(q.options).map((opt, j) => (
                          <label key={j} className={`flex items-center gap-2 p-2 rounded-lg cursor-pointer border transition-colors
                            ${answers[q.id] === opt ? 'border-primary bg-primary/10' : 'border-base-200 hover:border-primary/40'}`}>
                            <input type="radio" name={`q${q.id}`} value={opt}
                              checked={answers[q.id] === opt}
                              onChange={() => setAnswers(prev => ({ ...prev, [q.id]: opt }))}
                              className="radio radio-primary radio-sm" />
                            <span className="text-sm">{opt}</span>
                          </label>
                        ))}
                      </div>
                    ) : (
                      <textarea className="textarea textarea-bordered w-full h-24 text-sm"
                        placeholder="Write your answer…"
                        value={answers[q.id] || ''}
                        onChange={e => setAnswers(prev => ({ ...prev, [q.id]: e.target.value }))} />
                    )}
                  </div>
                </motion.div>
              ))}
              <button className="btn btn-success w-full gap-2" onClick={submitExam}>
                <CheckCircle size={16} /> Submit Exam
              </button>
            </motion.div>
          )}

          {/* Submitted */}
          {taking && submitted && (
            <motion.div key="submitted" initial={{ opacity: 0 }} animate={{ opacity: 1 }}
              className="card bg-success/10 border border-success/30 shadow-md text-center py-16">
              <CheckCircle size={48} className="text-success mx-auto mb-4" />
              <p className="text-xl font-bold">Exam Submitted!</p>
              <p className="text-base-content/50 mt-1">Your answers have been saved. Results will appear below once graded.</p>
              <button className="btn btn-ghost mt-4" onClick={() => { setTaking(null); setSubmitted(false); }}>
                Back to Exams
              </button>
            </motion.div>
          )}

          {/* Browse */}
          {!taking && (
            <motion.div key="browse" initial={{ opacity: 0 }} animate={{ opacity: 1 }} className="space-y-6">
              <div>
                <h2 className="font-bold mb-3">Available Exams</h2>
                {published.length === 0 ? (
                  <p className="text-base-content/40 text-sm">No published exams yet.</p>
                ) : (
                  <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                    {published.map(e => (
                      <div key={e.id} className="card bg-base-100 shadow-sm border border-base-200">
                        <div className="card-body p-4">
                          <p className="font-bold text-sm">{e.title}</p>
                          <p className="text-xs text-base-content/50">{e.course}</p>
                          <div className="flex gap-2 mt-2 flex-wrap">
                            <span className="badge badge-outline badge-sm">{e.examType}</span>
                            <span className="badge badge-outline badge-sm">{e.durationMinutes} min</span>
                            <span className="badge badge-outline badge-sm">{e.totalMarks} marks</span>
                          </div>
                          <button className="btn btn-primary btn-sm mt-3" onClick={() => startExam(e)}>
                            Start Exam
                          </button>
                        </div>
                      </div>
                    ))}
                  </div>
                )}
              </div>

              {mySubmissions.length > 0 && (
                <div>
                  <h2 className="font-bold mb-3">My Submissions</h2>
                  <div className="space-y-2">
                    {mySubmissions.map(s => (
                      <div key={s.id} className="card bg-base-100 shadow-sm border border-base-200">
                        <div className="card-body p-4 flex-row items-center justify-between flex-wrap gap-3">
                          <div>
                            <p className="font-medium text-sm">{s.exam}</p>
                            <p className="text-xs text-base-content/40">{s.course}</p>
                          </div>
                          <div className="text-right">
                            {s.aiScore >= 0
                              ? <p className="font-bold text-primary">{s.aiScore}/{s.maxScore}</p>
                              : <p className="text-xs text-base-content/40">Awaiting grading</p>}
                            <p className="text-xs text-base-content/40">{new Date(s.submittedAt).toLocaleDateString()}</p>
                          </div>
                        </div>
                      </div>
                    ))}
                  </div>
                </div>
              )}
            </motion.div>
          )}
        </AnimatePresence>
      </div>
    );
  }

  // ── Admin View ────────────────────────────────────────────────────────
  return (
    <div className="max-w-5xl mx-auto px-4 py-10">
      <motion.div initial={{ opacity: 0, y: 20 }} animate={{ opacity: 1, y: 0 }} className="mb-8">
        <h1 className="text-3xl font-bold flex items-center gap-3">
          <Sparkles className="text-primary" size={32} /> AI Exam Manager
        </h1>
      </motion.div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        {/* Generate Exam */}
        <div className="card bg-base-100 shadow-md">
          <div className="card-body space-y-3">
            <h2 className="font-bold">Generate Exam</h2>
            <input className="input input-bordered w-full input-sm" placeholder="Course ID (e.g. 1)"
              value={courseId} onChange={e => setCourseId(e.target.value)} type="number" />
            <input className="input input-bordered w-full input-sm" placeholder="Topic (e.g. Recursion)"
              value={topic} onChange={e => setTopic(e.target.value)} />
            <div className="flex gap-3">
              <select className="select select-bordered select-sm flex-1"
                value={examType} onChange={e => setExamType(e.target.value)}>
                <option value="MCQ">MCQ</option>
                <option value="SHORT_ANSWER">Short Answer</option>
                <option value="MIXED">Mixed</option>
              </select>
              <div className="flex items-center gap-2">
                <span className="text-sm">{numQuestions}Q</span>
                <input type="range" min={3} max={15} value={numQuestions}
                  onChange={e => setNum(Number(e.target.value))}
                  className="range range-primary range-xs w-20" />
              </div>
            </div>
            <button className="btn btn-primary gap-2" onClick={generateExam} disabled={generating}>
              {generating ? <span className="loading loading-spinner loading-sm" /> : <Sparkles size={14} />}
              {generating ? 'Generating…' : 'Generate with AI'}
            </button>
          </div>
        </div>

        {/* Submissions panel */}
        <div className="card bg-base-100 shadow-md">
          <div className="card-body space-y-3">
            <h2 className="font-bold">Submissions & Grading</h2>
            <input className="input input-bordered w-full input-sm" placeholder="Exam ID"
              value={adminExamId ?? ''} onChange={e => setAdminExamId(Number(e.target.value))} type="number" />
            <div className="flex gap-2">
              <button className="btn btn-sm btn-outline flex-1" onClick={() => adminExamId && loadSubmissions(adminExamId)}>
                Load Submissions
              </button>
              <button className="btn btn-sm btn-success flex-1 gap-1" onClick={gradeAll} disabled={grading}>
                {grading ? <span className="loading loading-spinner loading-xs" /> : null}
                AI Grade All
              </button>
              <button className="btn btn-sm btn-warning flex-1 gap-1" onClick={detectPlagiarism}>
                <AlertTriangle size={12} /> Plagiarism
              </button>
            </div>
            {adminSubs.length > 0 && (
              <div className="overflow-auto max-h-60">
                <table className="table table-xs">
                  <thead><tr><th>Student</th><th>Score</th><th>Plagiarism</th><th>Submitted</th></tr></thead>
                  <tbody>
                    {adminSubs.map(s => (
                      <tr key={s.id}>
                        <td>{s.student}</td>
                        <td>{s.aiScore >= 0 ? `${s.aiScore}/${s.maxScore}` : '—'}</td>
                        <td>
                          {s.plagiarismScore > 70
                            ? <span className="badge badge-error badge-xs">{s.plagiarismScore}%</span>
                            : <span className="text-base-content/30">—</span>}
                        </td>
                        <td className="text-xs">{s.submittedAt ? new Date(s.submittedAt).toLocaleDateString() : '—'}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
            {plagiarismResults.length > 0 && (
              <div className="alert alert-warning text-xs">
                <AlertTriangle size={14} />
                <div>
                  {plagiarismResults.map((p, i) => (
                    <p key={i}>{p.student1} ↔ {p.student2}: {p.similarity}% ({p.flag})</p>
                  ))}
                </div>
              </div>
            )}
          </div>
        </div>
      </div>

      {/* Generated Exam Preview */}
      {generated && (
        <motion.div initial={{ opacity: 0, y: 16 }} animate={{ opacity: 1, y: 0 }} className="card bg-base-100 shadow-md mt-6">
          <div className="card-body">
            <div className="flex items-center justify-between flex-wrap gap-3">
              <div>
                <p className="font-bold">{generated.title}</p>
                <p className="text-xs text-base-content/40">{generated.questionCount} questions · {generated.totalMarks} marks</p>
              </div>
              <div className="flex gap-2">
                <span className={`badge ${generated.status === 'PUBLISHED' ? 'badge-success' : 'badge-warning'}`}>
                  {generated.status}
                </span>
                {generated.status === 'DRAFT' && (
                  <button className="btn btn-success btn-sm" onClick={publishExam} disabled={publishing}>
                    {publishing ? <span className="loading loading-spinner loading-xs" /> : null}
                    Publish
                  </button>
                )}
              </div>
            </div>
            <div className="divider my-2" />
            <div className="space-y-3 max-h-80 overflow-auto">
              {generated.questions.map((q, i) => (
                <div key={q.id} className="text-sm border-b border-base-200 pb-2">
                  <p className="font-medium"><span className="badge badge-sm badge-outline mr-1">Q{i + 1}</span>{q.questionText}</p>
                  <p className="text-xs text-success mt-1">✓ {q.correctAnswer}</p>
                </div>
              ))}
            </div>
          </div>
        </motion.div>
      )}
    </div>
  );
}
