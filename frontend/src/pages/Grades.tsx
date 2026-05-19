import { useEffect, useState } from 'react';
import { GraduationCap } from 'lucide-react';
import api from '../api/apiClient';

interface Grade {
  id: number; grade: string; score: number; maxScore: number;
  examType: string; semester: string; academicYear: string;
  course: { name: string }; student: { personId: number };
}
interface Summary { averagePercentage: number; overallLetterGrade: string; totalGrades: number; distribution: Record<string, number>; }

const gradeColor: Record<string, string> = { A: 'badge-success', B: 'badge-info', C: 'badge-warning', D: 'badge-warning', F: 'badge-error' };

export default function Grades() {
  const [grades, setGrades]     = useState<Grade[]>([]);
  const [summary, setSummary]   = useState<Summary | null>(null);
  const [studentId, setStudentId] = useState('');
  const [loading, setLoading]   = useState(false);

  const load = (id: string) => {
    if (!id) return;
    setLoading(true);
    Promise.all([
      api.get(`/grades/student/${id}`),
      api.get(`/grades/student/${id}/summary`),
    ]).then(([g, s]) => {
      setGrades(g.data);
      setSummary(s.data);
    }).finally(() => setLoading(false));
  };

  return (
    <div>
      <h1 className="text-2xl font-bold mb-6 flex items-center gap-2">
        <GraduationCap className="text-primary" size={24} /> Grades
      </h1>

      <div className="flex gap-2 mb-6">
        <input type="number" className="input input-bordered w-40" placeholder="Student ID"
          value={studentId} onChange={(e) => setStudentId(e.target.value)} />
        <button className="btn btn-primary" onClick={() => load(studentId)} disabled={loading}>Load</button>
      </div>

      {summary && (
        <div className="grid grid-cols-3 gap-4 mb-6">
          <div className="stat bg-base-100 rounded-xl shadow">
            <div className="stat-title">Average</div>
            <div className="stat-value text-primary">{summary.averagePercentage}%</div>
          </div>
          <div className="stat bg-base-100 rounded-xl shadow">
            <div className="stat-title">Overall Grade</div>
            <div className={`stat-value badge ${gradeColor[summary.overallLetterGrade] ?? 'badge-ghost'} text-2xl`}>
              {summary.overallLetterGrade}
            </div>
          </div>
          <div className="stat bg-base-100 rounded-xl shadow">
            <div className="stat-title">Total Entries</div>
            <div className="stat-value">{summary.totalGrades}</div>
          </div>
        </div>
      )}

      {loading ? (
        <div className="flex justify-center py-10"><span className="loading loading-spinner loading-lg" /></div>
      ) : (
        <div className="overflow-x-auto">
          <table className="table table-zebra bg-base-100 rounded-xl shadow">
            <thead>
              <tr><th>Course</th><th>Type</th><th>Score</th><th>Grade</th><th>Semester</th></tr>
            </thead>
            <tbody>
              {grades.map((g) => (
                <tr key={g.id}>
                  <td className="font-medium">{g.course?.name}</td>
                  <td><span className="badge badge-ghost badge-sm">{g.examType}</span></td>
                  <td>{g.score}/{g.maxScore}</td>
                  <td><span className={`badge ${gradeColor[g.grade] ?? 'badge-ghost'}`}>{g.grade}</span></td>
                  <td>{g.semester} {g.academicYear}</td>
                </tr>
              ))}
              {grades.length === 0 && !loading && (
                <tr><td colSpan={5} className="text-center text-base-content/40 py-8">Enter a student ID to load grades</td></tr>
              )}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
