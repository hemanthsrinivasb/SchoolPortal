import { useEffect, useState } from 'react';
import { ClipboardList } from 'lucide-react';
import toast from 'react-hot-toast';
import api from '../api/apiClient';

interface Assignment {
  id: number; title: string; description: string; dueDate: string;
  maxScore: number; status: string; course: { name: string };
}

const statusBadge: Record<string, string> = { PUBLISHED: 'badge-success', DRAFT: 'badge-ghost', CLOSED: 'badge-error' };

export default function Assignments() {
  const [courseId, setCourseId]   = useState('');
  const [assignments, setAssignments] = useState<Assignment[]>([]);
  const [loading, setLoading]     = useState(false);

  const load = (id: string) => {
    if (!id) return;
    setLoading(true);
    api.get(`/assignments/course/${id}`).then((r) => setAssignments(r.data)).finally(() => setLoading(false));
  };

  const submitAssignment = async (assignmentId: number) => {
    const studentId = prompt('Enter your student ID:');
    const content   = prompt('Paste your submission content:');
    if (!studentId || !content) return;
    try {
      await api.post(`/assignments/${assignmentId}/submit`, { studentId, content });
      toast.success('Assignment submitted!');
    } catch {
      toast.error('Submission failed');
    }
  };

  return (
    <div>
      <h1 className="text-2xl font-bold mb-6 flex items-center gap-2">
        <ClipboardList className="text-primary" size={24} /> Assignments
      </h1>

      <div className="flex gap-2 mb-6">
        <input type="number" className="input input-bordered w-40" placeholder="Course ID"
          value={courseId} onChange={(e) => setCourseId(e.target.value)} />
        <button className="btn btn-primary" onClick={() => load(courseId)} disabled={loading}>Load</button>
      </div>

      {loading ? (
        <div className="flex justify-center py-10"><span className="loading loading-spinner loading-lg" /></div>
      ) : (
        <div className="space-y-3">
          {assignments.map((a) => (
            <div key={a.id} className="card bg-base-100 shadow-md">
              <div className="card-body p-5">
                <div className="flex items-start justify-between gap-4">
                  <div>
                    <h3 className="font-semibold">{a.title}</h3>
                    <p className="text-sm text-base-content/60 mt-1">{a.course?.name}</p>
                    {a.description && <p className="text-sm mt-2">{a.description}</p>}
                    <div className="flex gap-2 mt-2 text-xs text-base-content/50">
                      {a.dueDate && <span>Due: {new Date(a.dueDate).toLocaleDateString()}</span>}
                      {a.maxScore && <span>• Max score: {a.maxScore}</span>}
                    </div>
                  </div>
                  <div className="flex flex-col items-end gap-2">
                    <span className={`badge ${statusBadge[a.status] ?? 'badge-ghost'}`}>{a.status}</span>
                    {a.status === 'PUBLISHED' && (
                      <button className="btn btn-sm btn-primary" onClick={() => submitAssignment(a.id)}>
                        Submit
                      </button>
                    )}
                  </div>
                </div>
              </div>
            </div>
          ))}
          {assignments.length === 0 && (
            <p className="text-center text-base-content/40 py-10">Enter a course ID to load assignments</p>
          )}
        </div>
      )}
    </div>
  );
}
