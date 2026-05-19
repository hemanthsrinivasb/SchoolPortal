import { useEffect, useState } from 'react';
import { motion } from 'framer-motion';
import { BookOpen } from 'lucide-react';
import api from '../api/apiClient';

interface Course { courseId: number; name: string; fees: string; }

export default function Courses() {
  const [courses, setCourses] = useState<Course[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    api.get('/courses').then((r) => setCourses(r.data)).finally(() => setLoading(false));
  }, []);

  if (loading) return <div className="flex justify-center py-20"><span className="loading loading-spinner loading-lg" /></div>;

  return (
    <div>
      <h1 className="text-2xl font-bold mb-6 flex items-center gap-2">
        <BookOpen className="text-primary" size={24} /> Courses
      </h1>
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
        {courses.map((c, i) => (
          <motion.div key={c.courseId}
            className="card bg-base-100 shadow-md hover:shadow-xl transition-shadow"
            initial={{ opacity: 0, y: 16 }} animate={{ opacity: 1, y: 0 }}
            transition={{ delay: i * 0.05 }}
            whileHover={{ scale: 1.015 }}
          >
            <div className="card-body">
              <div className="w-10 h-10 rounded-xl bg-primary/10 flex items-center justify-center mb-2">
                <BookOpen size={20} className="text-primary" />
              </div>
              <h2 className="card-title text-base">{c.name}</h2>
              {c.fees && <p className="text-sm text-success font-medium">Fee: {c.fees}</p>}
            </div>
          </motion.div>
        ))}
      </div>
      {courses.length === 0 && (
        <p className="text-center text-base-content/40 mt-20">No courses found.</p>
      )}
    </div>
  );
}
