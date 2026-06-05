import { motion } from 'framer-motion';
import { Bot } from 'lucide-react';
import { useChatStore } from '../../store/chatStore';

export default function ChatbotButton() {
  const { isOpen, toggleChat } = useChatStore();

  return (
    <motion.button
      onClick={toggleChat}
      className="fixed bottom-6 right-6 z-[999] w-14 h-14 rounded-full bg-gradient-to-tr from-[#8b5cf6] to-[#06b6d4] text-white shadow-[0_0_20px_rgba(139,92,246,0.4)] hover:shadow-[0_0_30px_rgba(6,182,212,0.6)] flex items-center justify-center cursor-pointer border border-white/10"
      whileHover={{ scale: 1.1 }}
      whileTap={{ scale: 0.95 }}
      initial={{ scale: 0 }}
      animate={{ scale: 1 }}
      transition={{ type: 'spring', stiffness: 300, damping: 20 }}
    >
      {!isOpen && (
        <span className="absolute -top-0.5 -right-0.5 w-3.5 h-3.5 rounded-full bg-cyan-400 animate-ping border border-black" />
      )}
      <Bot size={24} className={isOpen ? 'rotate-12 transition-transform' : 'animate-pulse'} />
    </motion.button>
  );
}
