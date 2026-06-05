import { useEffect, useRef, useState, useCallback } from 'react';
import { AnimatePresence, motion } from 'framer-motion';
import { X, Trash2, Send, Bot, Mic, MicOff, Volume2, VolumeX, Settings } from 'lucide-react';
import { useLocation } from 'react-router-dom';
import { useChatStore } from '../../store/chatStore';
import api from '../../api/apiClient';

// ── Browser speech API types ──────────────────────────────────────────────────
declare global {
  interface Window {
    SpeechRecognition?: any;
    webkitSpeechRecognition?: any;
  }
}

const SUGGESTIONS = [
  "What classes do I have today?",
  "Show my attendance summary",
  "What are my recent grades?",
  "Any upcoming assignments?",
  "How is my academic performance?",
];

export default function ChatPanel() {
  const { isOpen, toggleChat, messages, addMessage, setTyping, isTyping, clear } = useChatStore();
  const location = useLocation();

  // ── Input & voice state ───────────────────────────────────────────────────
  const [input, setInput]               = useState('');
  const [listening, setListening]       = useState(false);
  const [voiceResponse, setVoiceResponse] = useState(false);
  const [showSettings, setShowSettings] = useState(false);
  const [speechRate, setSpeechRate]     = useState(1.0);
  const [voices, setVoices]             = useState<SpeechSynthesisVoice[]>([]);
  const [selectedVoice, setSelectedVoice] = useState<string>('');
  const [spaceHeld, setSpaceHeld]       = useState(false);

  const bottomRef   = useRef<HTMLDivElement>(null);
  const recogRef    = useRef<any>(null);

  // ── Route map helper ──────────────────────────────────────────────────────
  const getPageContext = (path: string) => {
    switch (path) {
      case '/login':
        return 'The user is on the Sign In / Login page. Prefilled admin credentials (admin@school.com / admin123) are available on screen.';
      case '/register':
        return 'The user is on the Registration page.';
      case '/dashboard':
        return 'The user is on the main Dashboard page which displays the overview, stats, campus twin monitoring and quick links.';
      case '/courses':
        return 'The user is on the Courses page viewing all academic modules and their tuition fees.';
      case '/grades':
        return 'The user is on the Grades page tracking exam grades and GPA milestones.';
      case '/assignments':
        return 'The user is on the Assignments page checking task due dates and statuses.';
      case '/timetable':
        return 'The user is on the Timetable page viewing their weekly class schedule.';
      case '/notifications':
        return 'The user is on the Notifications page viewing alerts, security updates, and system logs.';
      case '/tutor':
        return 'The user is on the AI Tutor companion workspace.';
      case '/predictions':
        return 'The user is on the AI Predictive analytics page showing student failure risks, grade projections and enrollment trends.';
      case '/exams':
        return 'The user is on the Exam schedule and management dashboard.';
      case '/timetable-generator':
        return 'The user is on the AI Timetable Generator workspace.';
      case '/campus-twin':
        return 'The user is on the interactive 3D Campus Digital Twin layout page.';
      case '/anomaly-dashboard':
        return 'The user is on the Security & Anomaly Dashboard monitoring campus events.';
      default:
        return `The user is browsing the page at path: ${path}`;
    }
  };

  // ── Scroll to bottom on new messages ─────────────────────────────────────
  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages, isTyping]);

  // ── Load available TTS voices ─────────────────────────────────────────────
  useEffect(() => {
    const load = () => {
      const v = window.speechSynthesis?.getVoices() ?? [];
      if (v.length > 0) {
        setVoices(v);
        setSelectedVoice(v[0]?.name ?? '');
      }
    };
    load();
    window.speechSynthesis?.addEventListener('voiceschanged', load);
    return () => window.speechSynthesis?.removeEventListener('voiceschanged', load);
  }, []);

  // ── Push-to-talk with Space bar ────────────────────────────────────────────
  useEffect(() => {
    if (!isOpen) return;
    const onDown = (e: KeyboardEvent) => {
      if (e.code === 'Space' && e.target === document.body && !spaceHeld) {
        e.preventDefault();
        setSpaceHeld(true);
        startListening();
      }
    };
    const onUp = (e: KeyboardEvent) => {
      if (e.code === 'Space' && spaceHeld) {
        setSpaceHeld(false);
        stopListening();
      }
    };
    window.addEventListener('keydown', onDown);
    window.addEventListener('keyup', onUp);
    return () => { window.removeEventListener('keydown', onDown); window.removeEventListener('keyup', onUp); };
  }, [isOpen, spaceHeld]);

  // ── Speech recognition ────────────────────────────────────────────────────
  const startListening = useCallback(() => {
    const SRClass = window.SpeechRecognition ?? window.webkitSpeechRecognition;
    if (!SRClass) return;
    const recog = new SRClass();
    recog.lang = 'en-US';
    recog.continuous = false;
    recog.interimResults = false;

    recog.onresult = (event: any) => {
      const transcript = event.results[0]?.[0]?.transcript ?? '';
      if (transcript) {
        setInput(prev => prev ? `${prev} ${transcript}` : transcript);
      }
    };

    recog.onend = () => {
      setListening(false);
      recogRef.current = null;
    };

    recog.onerror = () => {
      setListening(false);
      recogRef.current = null;
    };

    recog.start();
    recogRef.current = recog;
    setListening(true);
  }, []);

  const stopListening = useCallback(() => {
    recogRef.current?.stop();
    setListening(false);
  }, []);

  const toggleListening = () => {
    if (listening) stopListening();
    else startListening();
  };

  // ── Text-to-speech ────────────────────────────────────────────────────────
  const speak = useCallback((text: string) => {
    if (!voiceResponse || !window.speechSynthesis) return;
    window.speechSynthesis.cancel();
    const utter = new SpeechSynthesisUtterance(text);
    utter.rate = speechRate;
    if (selectedVoice) {
      const voice = voices.find(v => v.name === selectedVoice);
      if (voice) utter.voice = voice;
    }
    window.speechSynthesis.speak(utter);
  }, [voiceResponse, speechRate, selectedVoice, voices]);

  // ── Send message ──────────────────────────────────────────────────────────
  const send = async (text: string) => {
    const msg = text.trim();
    if (!msg || isTyping) return;
    setInput('');
    stopListening();
    addMessage('user', msg);
    setTyping(true);
    try {
      const contextDesc = getPageContext(location.pathname);
      const res = await api.post('/campus-chat/message', { message: msg, pageContext: contextDesc });
      const reply: string = res.data.response;
      addMessage('assistant', reply);
      speak(reply);
    } catch (err) {
      console.error(err);
      const errMsg = 'Sorry, the AI assistant is temporarily unavailable.';
      addMessage('assistant', errMsg);
      speak(errMsg);
    } finally {
      setTyping(false);
    }
  };

  return (
    <AnimatePresence>
      {isOpen && (
        <motion.div
          className="fixed bottom-24 right-6 z-[999] w-96 max-h-[75vh] flex flex-col bg-[#11121a]/90 backdrop-blur-xl border border-white/10 rounded-2xl shadow-[0_0_50px_-12px_rgba(139,92,246,0.4)] overflow-hidden"
          initial={{ opacity: 0, y: 40, scale: 0.95 }}
          animate={{ opacity: 1, y: 0, scale: 1 }}
          exit={{ opacity: 0, y: 40, scale: 0.95 }}
          transition={{ type: 'spring', stiffness: 320, damping: 28 }}
        >
          {/* Header */}
          <div className="flex items-center justify-between px-4 py-3 bg-gradient-to-r from-[#8b5cf6] to-[#06b6d4] text-white shrink-0 shadow-md">
            <div className="flex items-center gap-2">
              <Bot size={20} className="text-cyan-200 animate-bounce" style={{ animationDuration: '3s' }} />
              <span className="font-semibold text-sm tracking-wide font-display">Campus AI Assistant</span>
              {listening && (
                <span className="flex items-center gap-1 text-[10px] bg-red-500/20 text-red-300 rounded-full px-2 py-0.5 border border-red-500/30">
                  <span className="w-1.5 h-1.5 bg-red-400 rounded-full animate-ping" />
                  Live
                </span>
              )}
            </div>
            <div className="flex gap-1.5">
              <button
                onClick={() => setVoiceResponse(v => !v)}
                className={`p-1 rounded-md hover:bg-white/10 transition-colors text-white/80 hover:text-white ${voiceResponse ? 'text-white bg-white/10' : ''}`}
                title="Toggle voice responses"
              >
                {voiceResponse ? <Volume2 size={14} /> : <VolumeX size={14} />}
              </button>
              <button
                onClick={() => setShowSettings(s => !s)}
                className="p-1 rounded-md hover:bg-white/10 transition-colors text-white/80 hover:text-white"
                title="Voice settings"
              >
                <Settings size={14} />
              </button>
              <button onClick={clear} className="p-1 rounded-md hover:bg-white/10 transition-colors text-white/80 hover:text-white" title="Clear chat">
                <Trash2 size={14} />
              </button>
              <button onClick={toggleChat} className="p-1 rounded-md hover:bg-white/10 transition-colors text-white/80 hover:text-white" title="Close chat">
                <X size={15} />
              </button>
            </div>
          </div>

          {/* Voice settings drawer */}
          <AnimatePresence>
            {showSettings && (
              <motion.div
                className="bg-white/5 border-b border-white/5 px-4 py-3 shrink-0 space-y-2"
                initial={{ height: 0, opacity: 0 }} animate={{ height: 'auto', opacity: 1 }}
                exit={{ height: 0, opacity: 0 }}
              >
                <p className="text-[11px] font-semibold text-gray-400">Voice Settings</p>
                <div className="flex items-center gap-3">
                  <span className="text-[10px] text-gray-500 w-16">Rate {speechRate.toFixed(1)}x</span>
                  <input
                    type="range" min={0.5} max={2} step={0.1} value={speechRate}
                    onChange={e => setSpeechRate(Number(e.target.value))}
                    className="range range-xs accent-[#8b5cf6] flex-1 cursor-pointer bg-white/10"
                  />
                </div>
                {voices.length > 0 && (
                  <select
                    value={selectedVoice}
                    onChange={e => setSelectedVoice(e.target.value)}
                    className="w-full bg-[#1e1f29] border border-white/10 rounded-md px-2 py-1 text-xs text-gray-300 focus:outline-none focus:border-[#8b5cf6]"
                  >
                    {voices.map(v => (
                      <option key={v.name} value={v.name}>{v.name} ({v.lang})</option>
                    ))}
                  </select>
                )}
                <p className="text-[9px] text-gray-500">Hold Spacebar on the page body to speak (push-to-talk)</p>
              </motion.div>
            )}
          </AnimatePresence>

          {/* Messages */}
          <div className="flex-1 overflow-y-auto p-4 space-y-4 min-h-0 bg-gradient-to-b from-[#11121a]/20 to-[#0e0f14]/50">
            {messages.length === 0 && (
              <div className="text-center py-4 space-y-4">
                <div className="flex justify-center">
                  <div className="w-12 h-12 rounded-full bg-gradient-to-tr from-[#8b5cf6] to-[#06b6d4] flex items-center justify-center shadow-lg shadow-purple-500/10">
                    <Bot size={24} className="text-white" />
                  </div>
                </div>
                <div className="space-y-1">
                  <h4 className="text-sm font-semibold text-white font-display">Chat with AI Campus Manager</h4>
                  <p className="text-xs text-gray-400 max-w-[80%] mx-auto">Ask me about schedule, grades, assignments, or platform features!</p>
                </div>
                <div className="flex flex-col gap-1.5 px-2">
                  {SUGGESTIONS.map((s) => (
                    <button
                      key={s}
                      onClick={() => send(s)}
                      className="w-full text-left text-xs bg-white/5 border border-white/5 hover:border-[#8b5cf6]/40 hover:bg-[#8b5cf6]/10 text-gray-300 px-3.5 py-2.5 rounded-xl transition-all duration-200"
                    >
                      {s}
                    </button>
                  ))}
                </div>
                <p className="text-[10px] text-gray-500 mt-2">🎤 Click the mic or hold Spacebar to speak</p>
              </div>
            )}

            {messages.map((m) => (
              <motion.div key={m.id}
                className={`flex ${m.role === 'user' ? 'justify-end' : 'justify-start'}`}
                initial={{ opacity: 0, y: 8 }} animate={{ opacity: 1, y: 0 }}
              >
                <div className={`max-w-[85%] rounded-2xl px-4 py-2.5 text-xs leading-relaxed shadow-sm
                  ${m.role === 'user'
                    ? 'bg-[#8b5cf6] text-white rounded-br-none'
                    : 'bg-white/5 border border-white/5 text-gray-200 rounded-bl-none'}`}>
                  {m.content}
                </div>
              </motion.div>
            ))}

            {isTyping && (
              <div className="flex justify-start">
                <div className="bg-white/5 rounded-2xl rounded-bl-none px-4 py-3 flex gap-1 items-center">
                  {[0, 1, 2].map((i) => (
                    <span key={i} className="w-1.5 h-1.5 bg-[#8b5cf6] rounded-full animate-bounce"
                      style={{ animationDelay: `${i * 0.15}s` }} />
                  ))}
                </div>
              </div>
            )}
            <div ref={bottomRef} />
          </div>

          {/* Input */}
          <div className="p-3 border-t border-white/5 bg-[#0e0f14] shrink-0">
            <div className="flex gap-2">
              <button
                onClick={toggleListening}
                className={`btn btn-sm min-h-0 h-9 rounded-lg border-white/10 hover:bg-white/5 ${listening ? 'bg-red-500/20 border-red-500/30 text-red-400 hover:bg-red-500/20' : 'bg-transparent text-gray-400'}`}
                title={listening ? 'Stop listening' : 'Start voice input'}
              >
                {listening ? <MicOff size={15} /> : <Mic size={15} />}
              </button>
              <input
                className="flex-1 bg-white/5 border border-white/10 rounded-lg px-3 py-1.5 text-xs text-white placeholder-gray-500 focus:outline-none focus:border-[#8b5cf6]/50 focus:ring-1 focus:ring-[#8b5cf6]/30"
                placeholder={listening ? 'Listening…' : 'Ask anything…'}
                value={input}
                onChange={(e) => setInput(e.target.value)}
                onKeyDown={(e) => e.key === 'Enter' && !e.shiftKey && send(input)}
                disabled={isTyping}
              />
              <button
                className="h-9 w-9 flex items-center justify-center bg-gradient-to-tr from-[#8b5cf6] to-[#06b6d4] hover:from-[#7c3aed] hover:to-[#0891b2] text-white rounded-lg border-0 disabled:opacity-50 transition-all duration-200"
                onClick={() => send(input)}
                disabled={isTyping || !input.trim()}
              >
                <Send size={14} />
              </button>
            </div>
          </div>
        </motion.div>
      )}
    </AnimatePresence>
  );
}
