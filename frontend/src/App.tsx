import { Navigate, Route, Routes } from 'react-router-dom';
import { useAuthStore } from './store/authStore';
import Layout from './components/Layout/Layout';
import Login from './pages/Login';
import Register from './pages/Register';
import Dashboard from './pages/Dashboard';
import Courses from './pages/Courses';
import Grades from './pages/Grades';
import Assignments from './pages/Assignments';
import Timetable from './pages/Timetable';
import Notifications from './pages/Notifications';
import Tutor from './pages/Tutor';
import Predictions from './pages/Predictions';
import Exams from './pages/Exams';
import TimetableGenerator from './pages/TimetableGenerator';
import CampusTwin from './pages/CampusTwin';
import AnomalyDashboard from './pages/AnomalyDashboard';
import ChatbotButton from './components/Chatbot/ChatbotButton';
import ChatPanel from './components/Chatbot/ChatPanel';

const ProtectedRoute = ({ children }: { children: React.ReactNode }) => {
  const isLoggedIn = useAuthStore((s) => s.isLoggedIn());
  return isLoggedIn ? <>{children}</> : <Navigate to="/login" replace />;
};

const GuestRoute = ({ children }: { children: React.ReactNode }) => {
  const isLoggedIn = useAuthStore((s) => s.isLoggedIn());
  return isLoggedIn ? <Navigate to="/dashboard" replace /> : <>{children}</>;
};

export default function App() {
  return (
    <>
      <Routes>
        <Route path="/login"    element={<GuestRoute><Login /></GuestRoute>} />
        <Route path="/register" element={<GuestRoute><Register /></GuestRoute>} />

        <Route path="/" element={<ProtectedRoute><Layout /></ProtectedRoute>}>
          <Route index element={<Navigate to="/dashboard" replace />} />
          <Route path="dashboard"           element={<Dashboard />} />
          <Route path="courses"             element={<Courses />} />
          <Route path="grades"              element={<Grades />} />
          <Route path="assignments"         element={<Assignments />} />
          <Route path="timetable"           element={<Timetable />} />
          <Route path="notifications"       element={<Notifications />} />
          <Route path="tutor"               element={<Tutor />} />
          <Route path="predictions"         element={<Predictions />} />
          <Route path="exams"               element={<Exams />} />
          <Route path="timetable-generator" element={<TimetableGenerator />} />
          <Route path="campus-twin"         element={<CampusTwin />} />
          <Route path="anomaly-dashboard"   element={<AnomalyDashboard />} />
        </Route>

        <Route path="*" element={<Navigate to="/dashboard" replace />} />
      </Routes>
      <ChatbotButton />
      <ChatPanel />
    </>
  );
}
