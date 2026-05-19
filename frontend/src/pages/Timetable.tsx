import { useEffect, useState } from 'react';
import { Calendar } from 'lucide-react';
import api from '../api/apiClient';

interface TimetableEntry {
  id: number; dayOfWeek: string; startTime: string; endTime: string;
  room: string; teacherName: string; course: { name: string };
}

const DAYS = ['MON', 'TUE', 'WED', 'THU', 'FRI', 'SAT', 'SUN'];
const DAY_LABELS: Record<string, string> = {
  MON: 'Monday', TUE: 'Tuesday', WED: 'Wednesday', THU: 'Thursday',
  FRI: 'Friday', SAT: 'Saturday', SUN: 'Sunday',
};

export default function Timetable() {
  const [entries, setEntries] = useState<TimetableEntry[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    api.get('/timetable').then((r) => setEntries(r.data)).finally(() => setLoading(false));
  }, []);

  const byDay = DAYS.reduce((acc, d) => {
    acc[d] = entries.filter((e) => e.dayOfWeek === d);
    return acc;
  }, {} as Record<string, TimetableEntry[]>);

  if (loading) return <div className="flex justify-center py-20"><span className="loading loading-spinner loading-lg" /></div>;

  return (
    <div>
      <h1 className="text-2xl font-bold mb-6 flex items-center gap-2">
        <Calendar className="text-primary" size={24} /> Weekly Timetable
      </h1>

      <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-4">
        {DAYS.filter((d) => byDay[d].length > 0).map((day) => (
          <div key={day} className="card bg-base-100 shadow-md">
            <div className="card-body p-4">
              <h3 className="font-bold text-sm text-primary mb-3">{DAY_LABELS[day]}</h3>
              <div className="space-y-2">
                {byDay[day].map((e) => (
                  <div key={e.id} className="flex gap-3 items-start">
                    <div className="text-xs text-base-content/50 w-24 shrink-0 pt-0.5">
                      {e.startTime} – {e.endTime}
                    </div>
                    <div>
                      <p className="text-sm font-medium">{e.course?.name}</p>
                      <p className="text-xs text-base-content/50">
                        {e.room && `Room ${e.room}`}{e.teacherName && ` · ${e.teacherName}`}
                      </p>
                    </div>
                  </div>
                ))}
              </div>
            </div>
          </div>
        ))}
        {entries.length === 0 && (
          <p className="col-span-full text-center text-base-content/40 py-16">No timetable entries yet.</p>
        )}
      </div>
    </div>
  );
}
