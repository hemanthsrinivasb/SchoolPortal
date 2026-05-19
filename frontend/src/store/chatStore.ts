import { create } from 'zustand';

interface Message { id: string; role: 'user' | 'assistant'; content: string; }

interface ChatState {
  isOpen: boolean;
  messages: Message[];
  isTyping: boolean;
  toggleChat: () => void;
  addMessage: (role: 'user' | 'assistant', content: string) => void;
  setTyping: (v: boolean) => void;
  clear: () => void;
}

export const useChatStore = create<ChatState>((set) => ({
  isOpen: false,
  messages: [],
  isTyping: false,
  toggleChat: () => set((s) => ({ isOpen: !s.isOpen })),
  addMessage: (role, content) =>
    set((s) => ({ messages: [...s.messages, { id: crypto.randomUUID(), role, content }] })),
  setTyping: (isTyping) => set({ isTyping }),
  clear: () => set({ messages: [] }),
}));
