import { useState } from 'react';
import { motion, AnimatePresence } from 'framer-motion';
import { BookOpen, Brain, Calendar, CheckCircle, XCircle } from 'lucide-react';
import api from '../api/apiClient';
import toast from 'react-hot-toast';

type Tab = 'learn' | 'quiz' | 'studyplan';

interface QuizQuestion {
  question: string;
  options: string[];
  correctAnswer: string;
  explanation: string;
}

interface QuizResult {
  question: string;
  correctAnswer: string;
  studentAnswer: string;
  correct: boolean;
  explanation: string;
}

const fadeUp = { hidden: { opacity: 0, y: 20 }, show: { opacity: 1, y: 0, transition: { duration: 0.4 } } };

export default function Tutor() {
  const [tab, setTab] = useState<Tab>('learn');

  // Learn
  const [subject, setSubject]         = useState('');
  const [topic, setTopic]             = useState('');
  const [explanation, setExplanation] = useState('');
  const [learnLoading, setLearnLoading] = useState(false);

  // Quiz
  const [qSubject, setQSubject]   = useState('');
  const [qTopic, setQTopic]       = useState('');
  const [qCount, setQCount]       = useState(5);
  const [quizLoading, setQuizLoading] = useState(false);
  const [sessionId, setSessionId]   = useState<number | null>(null);
  const [questions, setQuestions]   = useState<QuizQuestion[]>([]);
  const [answers, setAnswers]       = useState<Record<number, string>>({});
  const [quizResult, setQuizResult] = useState<{ score: number; correct: number; total: number; results: QuizResult[] } | null>(null);
  const [submitLoading, setSubmitLoading] = useState(false);

  // Study plan
  const [examDate, setExamDate]   = useState('');
  const [plan, setPlan]           = useState('');
  const [planLoading, setPlanLoading] = useState(false);

  const explain = async () => {
    if (!topic.trim()) { toast.error('Enter a topic'); return; }
    setLearnLoading(true);
    setExplanation('');
    try {
      const res = await api.post('/tutor/explain', { subject, topic });
      setExplanation(res.data.explanation);
    } catch { toast.error('Explanation failed'); }
    finally { setLearnLoading(false); }
  };

  const generateQuiz = async () => {
    if (!qTopic.trim()) { toast.error('Enter a topic'); return; }
    setQuizLoading(true);
    setQuestions([]);
    setAnswers({});
    setQuizResult(null);
    try {
      const res = await api.post('/tutor/quiz', { subject: qSubject, topic: qTopic, numQuestions: qCount });
      setSessionId(res.data.sessionId);
      setQuestions(res.data.questions || []);
    } catch { toast.error('Quiz generation failed'); }
    finally { setQuizLoading(false); }
  };

  const submitQuiz = async () => {
    if (sessionId === null) return;
    setSubmitLoading(true);
    try {
      const payload = questions.map((_, i) => ({ answer: answers[i] || '' }));
      const res = await api.post(`/tutor/quiz/${sessionId}/submit`, { answers: payload });
      setQuizResult(res.data);
    } catch { toast.error('Submission failed'); }
    finally { setSubmitLoading(false); }
  };

  const generatePlan = async () => {
    if (!examDate) { toast.error('Select an exam date'); return; }
    setPlanLoading(true);
    setPlan('');
    try {
      const res = await api.post('/tutor/study-plan', { examDate });
      setPlan(res.data.plan);
    } catch { toast.error('Study plan generation failed'); }
    finally { setPlanLoading(false); }
  };

  const tabs: { key: Tab; label: string; icon: typeof BookOpen }[] = [
    { key: 'learn',     label: 'Learn',       icon: BookOpen },
    { key: 'quiz',      label: 'Quiz Me',      icon: Brain },
    { key: 'studyplan', label: 'Study Plan',   icon: Calendar },
  ];

  return (
    <div className="max-w-3xl mx-auto px-4 py-10">
      <motion.div initial={{ opacity: 0, y: 20 }} animate={{ opacity: 1, y: 0 }} className="mb-8">
        <h1 className="text-3xl font-bold flex items-center gap-3">
          <Brain className="text-primary" size={32} /> AI Tutor
        </h1>
        <p className="text-base-content/50 mt-1">Personalized explanations, quizzes, and study plans powered by AI.</p>
      </motion.div>

      {/* Tabs */}
      <div className="tabs tabs-boxed mb-6">
        {tabs.map(({ key, label, icon: Icon }) => (
          <button key={key} onClick={() => setTab(key)}
            className={`tab gap-2 ${tab === key ? 'tab-active' : ''}`}>
            <Icon size={16} /> {label}
          </button>
        ))}
      </div>

      <AnimatePresence mode="wait">
        {/* ── Learn Tab ── */}
        {tab === 'learn' && (
          <motion.div key="learn" variants={fadeUp} initial="hidden" animate="show" exit="hidden">
            <div className="card bg-base-100 shadow-md">
              <div className="card-body space-y-3">
                <h2 className="font-bold text-lg">Explain a Topic</h2>
                <input className="input input-bordered w-full" placeholder="Subject (e.g. Mathematics)"
                  value={subject} onChange={e => setSubject(e.target.value)} />
                <input className="input input-bordered w-full" placeholder="Topic (e.g. Differentiation)"
                  value={topic} onChange={e => setTopic(e.target.value)} />
                <button className="btn btn-primary gap-2" onClick={explain} disabled={learnLoading}>
                  {learnLoading ? <span className="loading loading-spinner loading-sm" /> : <BookOpen size={16} />}
                  {learnLoading ? 'Generating…' : 'Explain'}
                </button>
              </div>
            </div>

            {explanation && (
              <motion.div initial={{ opacity: 0, y: 16 }} animate={{ opacity: 1, y: 0 }}
                className="card bg-base-100 shadow-md mt-4">
                <div className="card-body">
                  <h3 className="font-bold mb-2">{topic}</h3>
                  <p className="text-sm text-base-content/80 whitespace-pre-wrap leading-relaxed">{explanation}</p>
                </div>
              </motion.div>
            )}
          </motion.div>
        )}

        {/* ── Quiz Tab ── */}
        {tab === 'quiz' && (
          <motion.div key="quiz" variants={fadeUp} initial="hidden" animate="show" exit="hidden" className="space-y-4">
            {!quizResult ? (
              <>
                <div className="card bg-base-100 shadow-md">
                  <div className="card-body space-y-3">
                    <h2 className="font-bold text-lg">Generate a Quiz</h2>
                    <div className="flex gap-3">
                      <input className="input input-bordered flex-1" placeholder="Subject"
                        value={qSubject} onChange={e => setQSubject(e.target.value)} />
                      <input className="input input-bordered flex-1" placeholder="Topic"
                        value={qTopic} onChange={e => setQTopic(e.target.value)} />
                    </div>
                    <div className="flex items-center gap-3">
                      <label className="label-text text-sm">Questions:</label>
                      <input type="range" min={3} max={10} value={qCount}
                        onChange={e => setQCount(Number(e.target.value))}
                        className="range range-primary range-sm flex-1" />
                      <span className="badge badge-primary">{qCount}</span>
                    </div>
                    <button className="btn btn-primary gap-2" onClick={generateQuiz} disabled={quizLoading}>
                      {quizLoading ? <span className="loading loading-spinner loading-sm" /> : <Brain size={16} />}
                      {quizLoading ? 'Generating…' : 'Generate Quiz'}
                    </button>
                  </div>
                </div>

                {questions.length > 0 && (
                  <div className="space-y-3">
                    {questions.map((q, i) => (
                      <motion.div key={i} initial={{ opacity: 0, y: 12 }} animate={{ opacity: 1, y: 0 }}
                        transition={{ delay: i * 0.05 }}
                        className="card bg-base-100 shadow-sm border border-base-200">
                        <div className="card-body p-4">
                          <p className="font-medium text-sm mb-3">
                            <span className="badge badge-primary badge-sm mr-2">Q{i + 1}</span>
                            {q.question}
                          </p>
                          <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                            {q.options.map((opt, j) => (
                              <label key={j} className={`flex items-center gap-2 p-2 rounded-lg cursor-pointer border transition-colors
                                ${answers[i] === opt ? 'border-primary bg-primary/10' : 'border-base-200 hover:border-primary/40'}`}>
                                <input type="radio" name={`q${i}`} value={opt}
                                  checked={answers[i] === opt}
                                  onChange={() => setAnswers(prev => ({ ...prev, [i]: opt }))}
                                  className="radio radio-primary radio-sm" />
                                <span className="text-sm">{opt}</span>
                              </label>
                            ))}
                          </div>
                        </div>
                      </motion.div>
                    ))}
                    <button className="btn btn-success w-full gap-2" onClick={submitQuiz} disabled={submitLoading}>
                      {submitLoading ? <span className="loading loading-spinner loading-sm" /> : <CheckCircle size={16} />}
                      {submitLoading ? 'Evaluating…' : 'Submit Quiz'}
                    </button>
                  </div>
                )}
              </>
            ) : (
              <motion.div initial={{ opacity: 0, y: 16 }} animate={{ opacity: 1, y: 0 }} className="space-y-4">
                <div className={`card shadow-md ${quizResult.score >= 70 ? 'bg-success/10 border border-success/30' : 'bg-warning/10 border border-warning/30'}`}>
                  <div className="card-body text-center">
                    <p className="text-4xl font-bold">{quizResult.score}%</p>
                    <p className="text-base-content/60">{quizResult.correct}/{quizResult.total} correct</p>
                    <p className={`badge mx-auto mt-1 ${quizResult.score >= 70 ? 'badge-success' : 'badge-warning'}`}>
                      {quizResult.score >= 70 ? 'Great job!' : 'Keep practising'}
                    </p>
                  </div>
                </div>
                {quizResult.results.map((r, i) => (
                  <div key={i} className={`card shadow-sm border ${r.correct ? 'border-success/30' : 'border-error/30'}`}>
                    <div className="card-body p-4">
                      <div className="flex items-start gap-2">
                        {r.correct ? <CheckCircle size={18} className="text-success mt-0.5 shrink-0" />
                                   : <XCircle    size={18} className="text-error mt-0.5 shrink-0" />}
                        <div className="text-sm space-y-1">
                          <p className="font-medium">{r.question}</p>
                          {!r.correct && <p className="text-error text-xs">Your answer: {r.studentAnswer || '(none)'}</p>}
                          <p className={`text-xs ${r.correct ? 'text-success' : 'text-base-content/60'}`}>
                            Correct: {r.correctAnswer}
                          </p>
                          {r.explanation && <p className="text-xs text-base-content/50">{r.explanation}</p>}
                        </div>
                      </div>
                    </div>
                  </div>
                ))}
                <button className="btn btn-ghost w-full" onClick={() => { setQuizResult(null); setAnswers({}); }}>
                  Try Again
                </button>
              </motion.div>
            )}
          </motion.div>
        )}

        {/* ── Study Plan Tab ── */}
        {tab === 'studyplan' && (
          <motion.div key="studyplan" variants={fadeUp} initial="hidden" animate="show" exit="hidden">
            <div className="card bg-base-100 shadow-md">
              <div className="card-body space-y-3">
                <h2 className="font-bold text-lg">Personalised Study Plan</h2>
                <p className="text-sm text-base-content/50">
                  AI analyses your grades to create a targeted study plan for your exam date.
                </p>
                <label className="label pb-1"><span className="label-text text-sm">Exam Date</span></label>
                <input type="date" className="input input-bordered w-full"
                  value={examDate} onChange={e => setExamDate(e.target.value)} />
                <button className="btn btn-primary gap-2" onClick={generatePlan} disabled={planLoading}>
                  {planLoading ? <span className="loading loading-spinner loading-sm" /> : <Calendar size={16} />}
                  {planLoading ? 'Generating…' : 'Generate My Plan'}
                </button>
              </div>
            </div>

            {plan && (
              <motion.div initial={{ opacity: 0, y: 16 }} animate={{ opacity: 1, y: 0 }}
                className="card bg-base-100 shadow-md mt-4">
                <div className="card-body">
                  <h3 className="font-bold mb-3">Your Study Plan</h3>
                  <pre className="text-sm text-base-content/80 whitespace-pre-wrap leading-relaxed font-sans">{plan}</pre>
                </div>
              </motion.div>
            )}
          </motion.div>
        )}
      </AnimatePresence>
    </div>
  );
}
