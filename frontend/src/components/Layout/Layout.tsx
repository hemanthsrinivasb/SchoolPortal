import { Outlet } from 'react-router-dom';
import Sidebar from './Sidebar';
import Navbar from './Navbar';
import ChatbotButton from '../Chatbot/ChatbotButton';
import ChatPanel from '../Chatbot/ChatPanel';

export default function Layout() {
  return (
    <div className="flex h-screen bg-base-200">
      <Sidebar />
      <div className="flex flex-col flex-1 overflow-hidden">
        <Navbar />
        <main className="flex-1 overflow-y-auto p-6">
          <Outlet />
        </main>
      </div>
      <ChatbotButton />
      <ChatPanel />
    </div>
  );
}
