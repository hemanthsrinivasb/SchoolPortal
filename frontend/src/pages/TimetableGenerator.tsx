import { useState, useEffect } from 'react';
import { motion } from 'framer-motion';
import { CalendarCog, Sparkles, Plus, AlertTriangle } from 'lucide-react';
import api from '../api/apiClient';
import toast from 'react-hot-toast';

interface Course { courseId: number; name: string }
interface Faculty { id: number; name: string; email: string; department: string; maxHoursPerWeek: number }
interface Room    { id: number; roomNumber: string; capacity: number; hasProjector: boolean; hasLab: boolean }
interface TimetableEntry {
  courseId: string; courseName: string; day: string;
  startTime: string; endTime: string; room: string; faculty: string;
}
interface Conflict { type: string; entry1: string; entry2: string; day: string; time: string }

const DAYS = ['MON', 'TUE', 'WED', 'THU', 'FRI'];

export default function TimetableGenerator() {
  const [courses, setCourses]         = useState<Course[]>([]);
  const [faculty, setFaculty]         = useState<Faculty[]>([]);
  const [rooms, setRooms]             = useState<Room[]>([]);
  const [selectedCourses, setSelectedCourses] = useState<number[]>([]);
  const [semester, setSemester]       = useState('Fall 2025');
  const [generating, setGenerating]   = useState(false);
  const [entries, setEntries]         = useState<TimetableEntry[]>([]);
  const [conflicts, setConflicts]     = useState<Conflict[]>([]);

  // Faculty form
  const [fName, setFName]   = useState('');
  const [fEmail, setFEmail] = useState('');
  const [fDept, setFDept]   = useState('');
  const [fHours, setFHours] = useState(20);
  const [addingF, setAddingF] = useState(false);

  // Room form
  const [rNum, setRNum]         = useState('');
  const [rCap, setRCap]         = useState(30);
  const [rProj, setRProj]       = useState(false);
  const [rLab, setRLab]         = useState(false);
  const [addingR, setAddingR]   = useState(false);

  useEffect(() => {
    api.get('/courses').then(r => setCourses(r.data)).catch(() => {});
    api.get('/ai-timetable/faculty').then(r => setFaculty(r.data)).catch(() => {});
    api.get('/ai-timetable/rooms').then(r => setRooms(r.data)).catch(() => {});
  }, []);

  const toggleCourse = (id: number) =>
    setSelectedCourses(prev => prev.includes(id) ? prev.filter(c => c !== id) : [...prev, id]);

  const generate = async () => {
    if (selectedCourses.length === 0) { toast.error('Select at least one course'); return; }
    setGenerating(true);
    setEntries([]);
    setConflicts([]);
    try {
      const res = await api.post('/ai-timetable/generate', { courseIds: selectedCourses, semester });
      setEntries(res.data.entries || []);
      setConflicts(res.data.conflicts || []);
      toast.success(`Generated ${res.data.saved} timetable entries!`);
    } catch { toast.error('Generation failed'); }
    finally { setGenerating(false); }
  };

  const addFaculty = async () => {
    if (!fName || !fDept) { toast.error('Fill in name and department'); return; }
    setAddingF(true);
    try {
      const res = await api.post('/ai-timetable/faculty', { name: fName, email: fEmail, department: fDept, maxHoursPerWeek: fHours });
      setFaculty(prev => [...prev, res.data]);
      setFName(''); setFEmail(''); setFDept('');
      toast.success('Faculty added!');
    } catch { toast.error('Failed to add faculty'); }
    finally { setAddingF(false); }
  };

  const addRoom = async () => {
    if (!rNum) { toast.error('Enter room number'); return; }
    setAddingR(true);
    try {
      const res = await api.post('/ai-timetable/rooms', { roomNumber: rNum, capacity: rCap, hasProjector: rProj, hasLab: rLab });
      setRooms(prev => [...prev, res.data]);
      setRNum('');
      toast.success('Room added!');
    } catch { toast.error('Failed to add room'); }
    finally { setAddingR(false); }
  };

  // Group entries by day for display
  const byDay: Record<string, TimetableEntry[]> = {};
  DAYS.forEach(d => { byDay[d] = entries.filter(e => e.day === d).sort((a, b) => a.startTime.localeCompare(b.startTime)); });

  return (
    <div className="max-w-6xl mx-auto px-4 py-10">
      <motion.div initial={{ opacity: 0, y: 20 }} animate={{ opacity: 1, y: 0 }} className="mb-8">
        <h1 className="text-3xl font-bold flex items-center gap-3">
          <CalendarCog className="text-primary" size={32} /> AI Timetable Generator
        </h1>
        <p className="text-base-content/50 mt-1">AI generates an optimised semester timetable from courses, faculty, and rooms.</p>
      </motion.div>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Left — Setup */}
        <div className="space-y-4 lg:col-span-1">
          {/* Course Selection */}
          <div className="card bg-base-100 shadow-md">
            <div className="card-body p-4">
              <h2 className="font-bold text-sm mb-2">Select Courses</h2>
              {courses.length === 0 && <p className="text-xs text-base-content/40">No courses found.</p>}
              <div className="space-y-1 max-h-48 overflow-auto">
                {courses.map(c => (
                  <label key={c.courseId} className="flex items-center gap-2 cursor-pointer hover:bg-base-200 rounded p-1">
                    <input type="checkbox" className="checkbox checkbox-primary checkbox-sm"
                      checked={selectedCourses.includes(c.courseId)}
                      onChange={() => toggleCourse(c.courseId)} />
                    <span className="text-sm">{c.name}</span>
                  </label>
                ))}
              </div>
              <p className="text-xs text-base-content/40 mt-2">{selectedCourses.length} selected</p>
            </div>
          </div>

          {/* Faculty */}
          <div className="card bg-base-100 shadow-md">
            <div className="card-body p-4">
              <h2 className="font-bold text-sm mb-2">Faculty ({faculty.length})</h2>
              <div className="space-y-1 max-h-28 overflow-auto mb-2">
                {faculty.map(f => (
                  <p key={f.id} className="text-xs text-base-content/70">{f.name} · {f.department}</p>
                ))}
              </div>
              <div className="collapse collapse-arrow border border-base-200 rounded-lg">
                <input type="checkbox" />
                <div className="collapse-title text-xs font-medium py-2 px-3"><Plus size={12} className="inline mr-1" />Add Faculty</div>
                <div className="collapse-content space-y-2 px-3 pb-3">
                  <input className="input input-xs input-bordered w-full" placeholder="Name" value={fName} onChange={e => setFName(e.target.value)} />
                  <input className="input input-xs input-bordered w-full" placeholder="Email" value={fEmail} onChange={e => setFEmail(e.target.value)} />
                  <input className="input input-xs input-bordered w-full" placeholder="Department" value={fDept} onChange={e => setFDept(e.target.value)} />
                  <div className="flex items-center gap-2">
                    <span className="text-xs">Max hrs/week:</span>
                    <input type="number" className="input input-xs input-bordered w-16" value={fHours} onChange={e => setFHours(Number(e.target.value))} />
                  </div>
                  <button className="btn btn-primary btn-xs w-full" onClick={addFaculty} disabled={addingF}>
                    {addingF ? <span className="loading loading-spinner loading-xs" /> : 'Add'}
                  </button>
                </div>
              </div>
            </div>
          </div>

          {/* Rooms */}
          <div className="card bg-base-100 shadow-md">
            <div className="card-body p-4">
              <h2 className="font-bold text-sm mb-2">Rooms ({rooms.length})</h2>
              <div className="space-y-1 max-h-24 overflow-auto mb-2">
                {rooms.map(r => (
                  <p key={r.id} className="text-xs text-base-content/70">{r.roomNumber} · cap {r.capacity}</p>
                ))}
              </div>
              <div className="collapse collapse-arrow border border-base-200 rounded-lg">
                <input type="checkbox" />
                <div className="collapse-title text-xs font-medium py-2 px-3"><Plus size={12} className="inline mr-1" />Add Room</div>
                <div className="collapse-content space-y-2 px-3 pb-3">
                  <input className="input input-xs input-bordered w-full" placeholder="Room Number" value={rNum} onChange={e => setRNum(e.target.value)} />
                  <div className="flex items-center gap-2">
                    <span className="text-xs">Capacity:</span>
                    <input type="number" className="input input-xs input-bordered w-20" value={rCap} onChange={e => setRCap(Number(e.target.value))} />
                  </div>
                  <label className="flex items-center gap-2 text-xs cursor-pointer">
                    <input type="checkbox" className="checkbox checkbox-xs" checked={rProj} onChange={e => setRProj(e.target.checked)} /> Projector
                  </label>
                  <label className="flex items-center gap-2 text-xs cursor-pointer">
                    <input type="checkbox" className="checkbox checkbox-xs" checked={rLab} onChange={e => setRLab(e.target.checked)} /> Lab
                  </label>
                  <button className="btn btn-primary btn-xs w-full" onClick={addRoom} disabled={addingR}>
                    {addingR ? <span className="loading loading-spinner loading-xs" /> : 'Add'}
                  </button>
                </div>
              </div>
            </div>
          </div>

          {/* Generate */}
          <div className="card bg-base-100 shadow-md">
            <div className="card-body p-4 space-y-3">
              <input className="input input-bordered input-sm w-full" placeholder="Semester (e.g. Fall 2025)"
                value={semester} onChange={e => setSemester(e.target.value)} />
              <button className="btn btn-primary w-full gap-2" onClick={generate} disabled={generating}>
                {generating ? <span className="loading loading-spinner loading-sm" /> : <Sparkles size={16} />}
                {generating ? 'Generating…' : 'Generate Timetable'}
              </button>
            </div>
          </div>
        </div>

        {/* Right — Results */}
        <div className="lg:col-span-2 space-y-4">
          {conflicts.length > 0 && (
            <div className="alert alert-warning">
              <AlertTriangle size={16} />
              <div>
                <p className="font-bold text-sm">{conflicts.length} conflict(s) detected:</p>
                {conflicts.map((c, i) => (
                  <p key={i} className="text-xs">{c.type}: {c.entry1} ↔ {c.entry2} ({c.day} {c.time})</p>
                ))}
              </div>
            </div>
          )}

          {entries.length === 0 && !generating && (
            <div className="card bg-base-100 shadow-md text-center py-24">
              <CalendarCog size={48} className="text-base-content/20 mx-auto mb-4" />
              <p className="text-base-content/40">Add faculty, rooms, select courses, then generate.</p>
            </div>
          )}

          {entries.length > 0 && (
            <motion.div initial={{ opacity: 0, y: 16 }} animate={{ opacity: 1, y: 0 }}
              className="card bg-base-100 shadow-md overflow-x-auto">
              <div className="card-body p-4">
                <h2 className="font-bold mb-3">Generated Timetable — {semester}</h2>
                <div className="grid grid-cols-5 gap-2">
                  {DAYS.map(day => (
                    <div key={day}>
                      <p className="text-xs font-bold text-center mb-2 text-primary">{day}</p>
                      <div className="space-y-2">
                        {byDay[day].length === 0
                          ? <p className="text-xs text-base-content/20 text-center">—</p>
                          : byDay[day].map((e, i) => (
                            <div key={i} className="bg-primary/10 border border-primary/20 rounded-lg p-2">
                              <p className="text-xs font-bold truncate">{e.courseName}</p>
                              <p className="text-xs text-base-content/60">{e.startTime}–{e.endTime}</p>
                              <p className="text-xs text-base-content/50 truncate">{e.room}</p>
                              <p className="text-xs text-base-content/40 truncate">{e.faculty}</p>
                            </div>
                          ))
                        }
                      </div>
                    </div>
                  ))}
                </div>
              </div>
            </motion.div>
          )}
        </div>
      </div>
    </div>
  );
}
