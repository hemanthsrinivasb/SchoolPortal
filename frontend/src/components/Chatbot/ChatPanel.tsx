import { useEffect, useRef, useState } from 'react';
import { AnimatePresence, motion } from 'framer-motion';
import { X, Trash2, Send, Bot } from 'lucide-react';
import { useChatStore } from '../../store/chatStore';
import api from '../../api/apiClient';

const SUGGESTIONS = [
  "What classes do I have today?",
  "Show my attendance summary",
  "What are my recent grades?",
  "Any upcoming assignments?",
  "How is my academic performance?",
];

export default function ChatPanel() {
  const { isOpen, toggleChat, messages, addMessage, setTyping, isTyping, clear } = useChatStore();
  const [input, setInput] = useState('');
  const bottomRef         = useRef<HTMLDivElement>(null);

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages, isTyping]);

  const send = async (text: string) => {
    const msg = text.trim();
    if (!msg || isTyping) return;
    setInput('');
    addMessage('user', msg);
    setTyping(true);
    try {
      const res = await api.post('/campus-chat/message', { message: msg });
      addMessage('assistant', res.data.response);
    } catch {
      addMessage('assistant', 'Sorry, the AI assistant is temporarily unavailable.');
    } finally {
      setTyping(false);
    }
  };

  return (
    <AnimatePresence>
      {isOpen && (
        <motion.div
          className="fixed bottom-24 right-6 z-50 w-96 max-h-[70vh] flex flex-col bg-base-100 rounded-2xl shadow-2xl border border-base-200 overflow-hidden"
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
            </div>
            <div className="flex gap-1">
              <button onClick={clear} className="btn btn-ghost btn-xs text-white opacity-80 hover:opacity-100">
                <Trash2 size={14} />
              </button>
              <button onClick={toggleChat} className="btn btn-ghost btn-xs text-white opacity-80 hover:opacity-100">
                <X size={16} />
              </button>
            </div>
          </div>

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
              </div>
            )}

            {messages.map((m) => (
              <motion.div key={m.id}
                className={`flex ${m.role === 'user' ? 'justify-end' : 'justify-start'}`}
                initial={{ opacity: 0, y: 8 }} animate={{ opacity: 1, y: 0 }}
              >
                <div className={`max-w-[80%] rounded-2xl px-3 py-2 text-sm whitespace-pre-wrap
                  ${m.role === 'user' ? 'bg-primary text-primary-content rounded-br-sm' : 'bg-base-200 text-base-content rounded-bl-sm'}`}>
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
              <input
                className="input input-bordered input-sm flex-1 text-sm"
                placeholder="Ask anything about your campus…"
                value={input}
                onChange={(e) => setInput(e.target.value)}
                onKeyDown={(e) => e.key === 'Enter' && !e.shiftKey && send(input)}
                disabled={isTyping}
              />
              <button className="btn btn-primary btn-sm" onClick={() => send(input)} disabled={isTyping || !input.trim()}>
                <Send size={16} />
              </button>
            </div>
          </div>
        </motion.div>
      )}
    </AnimatePresence>
  );
}
