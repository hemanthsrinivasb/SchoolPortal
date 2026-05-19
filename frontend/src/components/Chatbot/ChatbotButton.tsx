import { motion } from 'framer-motion';
import { Bot } from 'lucide-react';
import { useChatStore } from '../../store/chatStore';

export default function ChatbotButton() {
  const { isOpen, toggleChat, messages } = useChatStore();
  const unread = messages.filter((m) => m.role === 'assistant').length;

  return (
    <motion.button
      onClick={toggleChat}
      className="fixed bottom-6 right-6 z-50 w-14 h-14 rounded-full bg-gradient-to-br from-primary to-secondary text-white shadow-lg flex items-center justify-center"
      whileHover={{ scale: 1.1 }}
      whileTap={{ scale: 0.95 }}
      initial={{ scale: 0 }}
      animate={{ scale: 1 }}
      transition={{ type: 'spring', stiffness: 300, damping: 20 }}
    >
      {!isOpen && (
        <span className="absolute -top-1 -right-1 w-4 h-4 rounded-full bg-error animate-ping" />
      )}
      <Bot size={24} />
      {unread > 0 && !isOpen && (
        <span className="absolute -top-1 -right-1 w-5 h-5 rounded-full bg-error text-white text-xs flex items-center justify-center font-bold">
          {unread}
        </span>
      )}
    </motion.button>
  );
}
