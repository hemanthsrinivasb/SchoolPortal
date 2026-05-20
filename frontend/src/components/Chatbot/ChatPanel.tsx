import { useEffect, useRef, useState, useCallback } from 'react';
import { AnimatePresence, motion } from 'framer-motion';
import { X, Trash2, Send, Bot, Mic, MicOff, Volume2, VolumeX, Settings } from 'lucide-react';
import { useChatStore } from '../../store/chatStore';
import api from '../../api/apiClient';

// ── Browser speech API types ──────────────────────────────────────────────────
declare global {
  interface Window {
    SpeechRecognition?: new () => SpeechRecognition;
    webkitSpeechRecognition?: new () => SpeechRecognition;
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
  const recogRef    = useRef<SpeechRecognition | null>(null);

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

    recog.onresult = (event: SpeechRecognitionEvent) => {
      const transcript = event.results[0]?.[0]?.transcript ?? '';
      if (transcript) {
        setInput(prev => prev ? `${prev} ${transcript}` : transcript);
        // Auto-send after 1.5 s silence (handled by recognition end)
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
      const res = await api.post('/campus-chat/message', { message: msg });
      const reply: string = res.data.response;
      addMessage('assistant', reply);
      speak(reply);
    } catch {
      const err = 'Sorry, the AI assistant is temporarily unavailable.';
      addMessage('assistant', err);
      speak(err);
    } finally {
      setTyping(false);
    }
  };

  return (
    <AnimatePresence>
      {isOpen && (
        <motion.div
          className="fixed bottom-24 right-6 z-50 w-96 max-h-[75vh] flex flex-col bg-base-100 rounded-2xl shadow-2xl border border-base-200 overflow-hidden"
          initial={{ opacity: 0, y: 40, scale: 0.95 }}
          animate={{ opacity: 1, y: 0, scale: 1 }}
          exit={{ opacity: 0, y: 40, scale: 0.95 }}
          transition={{ type: 'spring', stiffness: 320, damping: 28 }}
        >
          {/* Header */}
          <div className="flex items-center justify-between px-4 py-3 bg-gradient-to-r from-primary to-secondary text-white shrink-0">
            <div className="flex items-center gap-2">
              <Bot size={20} />
              <span className="font-semibold text-sm">Campus AI Assistant</span>
              {listening && (
                <span className="flex items-center gap-1 text-xs bg-white/20 rounded-full px-2 py-0.5">
                  <span className="w-1.5 h-1.5 bg-red-400 rounded-full animate-pulse" />
                  Listening
                </span>
              )}
            </div>
            <div className="flex gap-1">
              <button
                onClick={() => setVoiceResponse(v => !v)}
                className={`btn btn-ghost btn-xs text-white opacity-80 hover:opacity-100 ${voiceResponse ? 'opacity-100' : ''}`}
                title="Toggle voice responses"
              >
                {voiceResponse ? <Volume2 size={14} /> : <VolumeX size={14} />}
              </button>
              <button
                onClick={() => setShowSettings(s => !s)}
                className="btn btn-ghost btn-xs text-white opacity-80 hover:opacity-100"
                title="Voice settings"
              >
                <Settings size={14} />
              </button>
              <button onClick={clear} className="btn btn-ghost btn-xs text-white opacity-80 hover:opacity-100">
                <Trash2 size={14} />
              </button>
              <button onClick={toggleChat} className="btn btn-ghost btn-xs text-white opacity-80 hover:opacity-100">
                <X size={16} />
              </button>
            </div>
          </div>

          {/* Voice settings drawer */}
          <AnimatePresence>
            {showSettings && (
              <motion.div
                className="bg-base-200 px-4 py-3 border-b border-base-300 shrink-0 space-y-2"
                initial={{ height: 0, opacity: 0 }} animate={{ height: 'auto', opacity: 1 }}
                exit={{ height: 0, opacity: 0 }}
              >
                <p className="text-xs font-semibold text-base-content/70">Voice Settings</p>
                <div className="flex items-center gap-3">
                  <span className="text-xs text-base-content/60 w-16">Rate {speechRate.toFixed(1)}x</span>
                  <input
                    type="range" min={0.5} max={2} step={0.1} value={speechRate}
                    onChange={e => setSpeechRate(Number(e.target.value))}
                    className="range range-xs range-primary flex-1"
                  />
                </div>
                {voices.length > 0 && (
                  <select
                    value={selectedVoice}
                    onChange={e => setSelectedVoice(e.target.value)}
                    className="select select-bordered select-xs w-full"
                  >
                    {voices.map(v => (
                      <option key={v.name} value={v.name}>{v.name} ({v.lang})</option>
                    ))}
                  </select>
                )}
                <p className="text-xs text-base-content/40">Hold Space anywhere to talk (push-to-talk)</p>
              </motion.div>
            )}
          </AnimatePresence>

          {/* Messages */}
          <div className="flex-1 overflow-y-auto p-3 space-y-3 min-h-0">
            {messages.length === 0 && (
              <div className="text-center py-4">
                <p className="text-sm text-base-content/50 mb-3">Ask me about your schedule, grades, or assignments!</p>
                <div className="flex flex-wrap gap-1 justify-center">
                  {SUGGESTIONS.map((s) => (
                    <button key={s} onClick={() => send(s)}
                      className="btn btn-xs btn-ghost border border-base-300 text-xs hover:border-primary hover:text-primary">
                      {s}
                    </button>
                  ))}
                </div>
                <p className="text-xs text-base-content/30 mt-3">🎤 Click the mic or hold Space to speak</p>
              </div>
            )}

            {messages.map((m) => (
              <motion.div key={m.id}
                className={`flex ${m.role === 'user' ? 'justify-end' : 'justify-start'}`}
                initial={{ opacity: 0, y: 8 }} animate={{ opacity: 1, y: 0 }}
              >
                <div className={`max-w-[80%] rounded-2xl px-3 py-2 text-sm whitespace-pre-wrap
                  ${m.role === 'user'
                    ? 'bg-primary text-primary-content rounded-br-sm'
                    : 'bg-base-200 text-base-content rounded-bl-sm'}`}>
                  {m.content}
                </div>
              </motion.div>
            ))}

            {isTyping && (
              <div className="flex justify-start">
                <div className="bg-base-200 rounded-2xl rounded-bl-sm px-4 py-2.5 flex gap-1">
                  {[0, 1, 2].map((i) => (
                    <span key={i} className="w-1.5 h-1.5 bg-base-content/40 rounded-full animate-bounce"
                      style={{ animationDelay: `${i * 0.15}s` }} />
                  ))}
                </div>
              </div>
            )}
            <div ref={bottomRef} />
          </div>

          {/* Input */}
          <div className="p-3 border-t border-base-200 shrink-0">
            <div className="flex gap-2">
              <button
                onClick={toggleListening}
                className={`btn btn-sm ${listening ? 'btn-error animate-pulse' : 'btn-outline'}`}
                title={listening ? 'Stop listening' : 'Start voice input'}
              >
                {listening ? <MicOff size={16} /> : <Mic size={16} />}
              </button>
              <input
                className="input input-bordered input-sm flex-1 text-sm"
                placeholder={listening ? 'Listening…' : 'Ask anything…'}
                value={input}
                onChange={(e) => setInput(e.target.value)}
                onKeyDown={(e) => e.key === 'Enter' && !e.shiftKey && send(input)}
                disabled={isTyping}
              />
              <button
                className="btn btn-primary btn-sm"
                onClick={() => send(input)}
                disabled={isTyping || !input.trim()}
              >
                <Send size={16} />
              </button>
            </div>
          </div>
        </motion.div>
      )}
    </AnimatePresence>
  );
}
