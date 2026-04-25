import { useState, useRef, useEffect } from 'react';
import { chatAPI, traceAPI } from '../api';
import {
  HiOutlinePaperAirplane,
  HiOutlineChevronDown,
  HiOutlineChevronRight,
  HiOutlineDocumentText,
  HiOutlineSparkles,
} from 'react-icons/hi2';

export default function ChatInterface() {
  const [messages, setMessages] = useState([]);
  const [input, setInput] = useState('');
  const [sessionId, setSessionId] = useState(null);
  const [streaming, setStreaming] = useState(false);
  const [expandedTrace, setExpandedTrace] = useState(null);
  const [traceData, setTraceData] = useState({});
  const messagesEndRef = useRef(null);

  useEffect(() => {
    messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages]);

  const handleSend = async () => {
    const query = input.trim();
    if (!query || streaming) return;

    const userMsg = { role: 'user', content: query, id: Date.now() };
    setMessages((prev) => [...prev, userMsg]);
    setInput('');
    setStreaming(true);

    const assistantMsg = {
      role: 'assistant',
      content: '',
      id: Date.now() + 1,
      streaming: true,
    };
    setMessages((prev) => [...prev, assistantMsg]);

    try {
      const response = await chatAPI.streamChat(query, sessionId);

      if (!response.ok) {
        throw new Error('Stream request failed');
      }

      const reader = response.body.getReader();
      const decoder = new TextDecoder();
      let fullContent = '';

      while (true) {
        const { done, value } = await reader.read();
        if (done) break;

        const chunk = decoder.decode(value, { stream: true });
        // Parse SSE data lines
        const lines = chunk.split('\n');
        for (const line of lines) {
          if (line.startsWith('data:')) {
            const data = line.slice(5).trim();
            if (data === '[DONE]') continue;
            fullContent += data;
            setMessages((prev) =>
              prev.map((m) =>
                m.id === assistantMsg.id
                  ? { ...m, content: fullContent }
                  : m
              )
            );
          } else if (line.trim() && !line.startsWith(':')) {
            // Plain text streaming
            fullContent += line;
            setMessages((prev) =>
              prev.map((m) =>
                m.id === assistantMsg.id
                  ? { ...m, content: fullContent }
                  : m
              )
            );
          }
        }
      }

      // Mark streaming complete
      setMessages((prev) =>
        prev.map((m) =>
          m.id === assistantMsg.id
            ? { ...m, streaming: false, content: fullContent }
            : m
        )
      );
    } catch (err) {
      console.error('Chat error:', err);
      setMessages((prev) =>
        prev.map((m) =>
          m.id === assistantMsg.id
            ? { ...m, streaming: false, content: 'Error: Failed to get response. Please try again.' }
            : m
        )
      );
    } finally {
      setStreaming(false);
    }
  };

  const loadTrace = async (traceId) => {
    if (traceData[traceId]) {
      setExpandedTrace(expandedTrace === traceId ? null : traceId);
      return;
    }
    try {
      const { data } = await traceAPI.getTrace(traceId);
      setTraceData((prev) => ({ ...prev, [traceId]: data }));
      setExpandedTrace(traceId);
    } catch (err) {
      console.error('Failed to load trace:', err);
    }
  };

  const handleKeyDown = (e) => {
    if (e.key === 'Enter' && !e.shiftKey) {
      e.preventDefault();
      handleSend();
    }
  };

  return (
    <div className="flex h-full">
      {/* Chat pane */}
      <div className="flex-1 flex flex-col">
        {/* Header */}
        <div className="px-8 py-4 border-b border-dark-700 bg-dark-900/50">
          <h1 className="text-lg font-semibold text-gray-100">Financial Assistant</h1>
          <p className="text-xs text-gray-500">
            Ask questions about your documents and market data
          </p>
        </div>

        {/* Messages */}
        <div className="flex-1 overflow-auto px-8 py-6 space-y-6">
          {messages.length === 0 && (
            <div className="flex flex-col items-center justify-center h-full text-center">
              <HiOutlineSparkles className="w-16 h-16 text-primary-400/30 mb-4" />
              <h2 className="text-xl font-semibold text-gray-300 mb-2">
                Ask anything about your financial documents
              </h2>
              <div className="space-y-2 text-sm text-gray-500 max-w-md">
                <p>"What are the key risk factors in the latest 10-K filing?"</p>
                <p>"Compare revenue growth between AAPL and MSFT filings"</p>
                <p>"What does the market news say about TSLA this week?"</p>
              </div>
            </div>
          )}

          {messages.map((msg) => (
            <div
              key={msg.id}
              className={`flex ${msg.role === 'user' ? 'justify-end' : 'justify-start'}`}
            >
              <div
                className={`max-w-2xl rounded-2xl px-5 py-3 ${
                  msg.role === 'user'
                    ? 'bg-primary-600 text-white'
                    : 'bg-dark-800 border border-dark-700 text-gray-200'
                }`}
              >
                <p className="whitespace-pre-wrap text-sm leading-relaxed">
                  {msg.content}
                  {msg.streaming && (
                    <span className="inline-block w-2 h-4 bg-primary-400 ml-1 animate-blink" />
                  )}
                </p>

                {/* Trace toggle for assistant messages */}
                {msg.role === 'assistant' && msg.traceId && !msg.streaming && (
                  <button
                    onClick={() => loadTrace(msg.traceId)}
                    className="flex items-center gap-1 mt-3 text-xs text-gray-500 hover:text-primary-400 transition-colors"
                  >
                    {expandedTrace === msg.traceId ? (
                      <HiOutlineChevronDown className="w-3 h-3" />
                    ) : (
                      <HiOutlineChevronRight className="w-3 h-3" />
                    )}
                    How I reasoned this
                  </button>
                )}

                {/* Inline trace */}
                {expandedTrace === msg.traceId && traceData[msg.traceId] && (
                  <div className="mt-3 pt-3 border-t border-dark-600 space-y-2">
                    {traceData[msg.traceId].map((step, i) => (
                      <div
                        key={i}
                        className="flex items-start gap-2 text-xs text-gray-400"
                      >
                        <span className="bg-dark-700 px-1.5 py-0.5 rounded text-gray-500 shrink-0">
                          #{step.stepOrder}
                        </span>
                        <div>
                          <span className="text-primary-400">{step.agentName}</span>
                          {' → '}
                          {step.action}
                          {step.toolName && (
                            <span className="text-yellow-400 ml-1">
                              [{step.toolName}]
                            </span>
                          )}
                        </div>
                      </div>
                    ))}
                  </div>
                )}
              </div>
            </div>
          ))}
          <div ref={messagesEndRef} />
        </div>

        {/* Input */}
        <div className="px-8 py-4 border-t border-dark-700 bg-dark-900/50">
          <div className="flex items-end gap-3">
            <textarea
              value={input}
              onChange={(e) => setInput(e.target.value)}
              onKeyDown={handleKeyDown}
              placeholder="Ask about your financial documents..."
              rows={1}
              className="input-field resize-none min-h-[44px] max-h-32"
              disabled={streaming}
            />
            <button
              onClick={handleSend}
              disabled={!input.trim() || streaming}
              className="btn-primary p-3 shrink-0"
            >
              <HiOutlinePaperAirplane className="w-5 h-5" />
            </button>
          </div>
        </div>
      </div>

      {/* Citations sidebar */}
      <div className="w-80 border-l border-dark-700 bg-dark-900/30 overflow-auto hidden lg:block">
        <div className="px-6 py-4 border-b border-dark-700">
          <h3 className="text-sm font-semibold text-gray-300">Source Citations</h3>
        </div>
        <div className="p-6">
          {messages.filter((m) => m.role === 'assistant' && m.content).length === 0 ? (
            <div className="text-center text-gray-600 text-sm py-8">
              <HiOutlineDocumentText className="w-8 h-8 mx-auto mb-2 opacity-50" />
              <p>Citations will appear here</p>
            </div>
          ) : (
            <div className="space-y-3">
              {messages
                .filter((m) => m.role === 'assistant')
                .flatMap((m) => {
                  // Extract citation patterns from message content
                  const citations = [];
                  const regex = /\[Source:\s*([^\]]+)\]/g;
                  let match;
                  while ((match = regex.exec(m.content)) !== null) {
                    citations.push(match[1].trim());
                  }
                  return citations;
                })
                .map((cite, i) => (
                  <div
                    key={i}
                    className="bg-dark-800 border border-dark-700 rounded-lg p-3 text-xs"
                  >
                    <div className="flex items-center gap-2 text-primary-400">
                      <HiOutlineDocumentText className="w-3.5 h-3.5" />
                      <span className="font-medium">{cite}</span>
                    </div>
                  </div>
                ))}
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
