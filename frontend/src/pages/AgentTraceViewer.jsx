import { useState } from 'react';
import { traceAPI } from '../api';
import {
  HiOutlineMagnifyingGlass,
  HiOutlineClock,
  HiOutlineCpuChip,
  HiOutlineViewfinderCircle,
} from 'react-icons/hi2';

const agentColors = {
  OrchestratorAgent: 'border-purple-500 bg-purple-500/10 text-purple-300',
  DocumentAgent: 'border-blue-500 bg-blue-500/10 text-blue-300',
  MarketNewsAgent: 'border-green-500 bg-green-500/10 text-green-300',
};

const agentDotColors = {
  OrchestratorAgent: 'bg-purple-400',
  DocumentAgent: 'bg-blue-400',
  MarketNewsAgent: 'bg-green-400',
};

export default function AgentTraceViewer() {
  const [queryId, setQueryId] = useState('');
  const [traces, setTraces] = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [selectedStep, setSelectedStep] = useState(null);

  const fetchTrace = async () => {
    if (!queryId.trim()) return;
    setLoading(true);
    setError('');
    try {
      const { data } = await traceAPI.getTrace(queryId.trim());
      setTraces(data);
      setSelectedStep(null);
    } catch (err) {
      setError('Failed to load trace. Check the Query ID and try again.');
      setTraces([]);
    } finally {
      setLoading(false);
    }
  };

  const totalLatency = traces.reduce((sum, t) => sum + (t.latencyMs || 0), 0);
  const totalTokens = traces.reduce((sum, t) => sum + (t.tokenCount || 0), 0);

  return (
    <div className="p-8">
      <div className="mb-8">
        <h1 className="text-2xl font-bold text-gray-100">Agent Trace Viewer</h1>
        <p className="text-gray-500 mt-1">
          Inspect the full reasoning chain for any query
        </p>
      </div>

      {/* Search */}
      <div className="flex items-center gap-3 mb-8">
        <div className="relative flex-1 max-w-lg">
          <HiOutlineMagnifyingGlass className="absolute left-4 top-1/2 -translate-y-1/2 w-5 h-5 text-gray-500" />
          <input
            type="text"
            value={queryId}
            onChange={(e) => setQueryId(e.target.value)}
            onKeyDown={(e) => e.key === 'Enter' && fetchTrace()}
            placeholder="Enter Query ID or Trace ID..."
            className="input-field pl-12"
          />
        </div>
        <button onClick={fetchTrace} disabled={loading} className="btn-primary">
          {loading ? 'Loading...' : 'Load Trace'}
        </button>
      </div>

      {error && (
        <div className="mb-6 p-4 bg-red-900/30 border border-red-700 rounded-lg text-red-300 text-sm">
          {error}
        </div>
      )}

      {traces.length > 0 && (
        <>
          {/* Summary stats */}
          <div className="grid grid-cols-3 gap-4 mb-8">
            <div className="card flex items-center gap-4">
              <div className="p-3 bg-primary-600/20 rounded-lg">
                <HiOutlineViewfinderCircle className="w-6 h-6 text-primary-400" />
              </div>
              <div>
                <p className="text-2xl font-bold text-gray-100">{traces.length}</p>
                <p className="text-xs text-gray-500">Total Steps</p>
              </div>
            </div>
            <div className="card flex items-center gap-4">
              <div className="p-3 bg-yellow-600/20 rounded-lg">
                <svg className="w-6 h-6 text-yellow-400" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                  <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 8v4l3 3m6-3a9 9 0 11-18 0 9 9 0 0118 0z" />
                </svg>
              </div>
              <div>
                <p className="text-2xl font-bold text-gray-100">{totalLatency}ms</p>
                <p className="text-xs text-gray-500">Total Latency</p>
              </div>
            </div>
            <div className="card flex items-center gap-4">
              <div className="p-3 bg-green-600/20 rounded-lg">
                <HiOutlineCpuChip className="w-6 h-6 text-green-400" />
              </div>
              <div>
                <p className="text-2xl font-bold text-gray-100">{totalTokens}</p>
                <p className="text-xs text-gray-500">Total Tokens</p>
              </div>
            </div>
          </div>

          {/* Timeline */}
          <div className="flex gap-6">
            {/* Steps list */}
            <div className="flex-1 space-y-1">
              {traces.map((trace, idx) => (
                <div
                  key={trace.id || idx}
                  onClick={() => setSelectedStep(trace)}
                  className={`relative flex items-start gap-4 p-4 rounded-lg cursor-pointer transition-all ${
                    selectedStep?.id === trace.id
                      ? 'bg-dark-800 border border-dark-600'
                      : 'hover:bg-dark-800/50 border border-transparent'
                  }`}
                >
                  {/* Timeline line */}
                  <div className="flex flex-col items-center">
                    <div
                      className={`w-3 h-3 rounded-full ${
                        agentDotColors[trace.agentName] || 'bg-gray-400'
                      }`}
                    />
                    {idx < traces.length - 1 && (
                      <div className="w-0.5 h-full bg-dark-600 mt-1 min-h-[2rem]" />
                    )}
                  </div>

                  <div className="flex-1 min-w-0">
                    <div className="flex items-center gap-2 mb-1">
                      <span
                        className={`text-xs px-2 py-0.5 rounded-full border ${
                          agentColors[trace.agentName] || 'border-gray-500 text-gray-400'
                        }`}
                      >
                        {trace.agentName}
                      </span>
                      <span className="text-xs text-gray-600">
                        Step {trace.stepOrder}
                      </span>
                      {trace.latencyMs > 0 && (
                        <span className="text-xs text-gray-600">
                          {trace.latencyMs}ms
                        </span>
                      )}
                    </div>
                    <p className="text-sm text-gray-300 truncate">{trace.action}</p>
                    {trace.toolName && (
                      <span className="text-xs text-yellow-400/70 mt-1 inline-block">
                        Tool: {trace.toolName}
                      </span>
                    )}
                  </div>
                </div>
              ))}
            </div>

            {/* Step detail panel */}
            <div className="w-96 shrink-0">
              {selectedStep ? (
                <div className="card sticky top-8">
                  <h3 className="text-sm font-semibold text-gray-200 mb-4">
                    Step Detail
                  </h3>
                  <div className="space-y-4 text-sm">
                    <div>
                      <p className="text-xs text-gray-500 mb-1">Agent</p>
                      <span
                        className={`text-xs px-2 py-0.5 rounded-full border ${
                          agentColors[selectedStep.agentName] || 'border-gray-500 text-gray-400'
                        }`}
                      >
                        {selectedStep.agentName}
                      </span>
                    </div>
                    <div>
                      <p className="text-xs text-gray-500 mb-1">Action</p>
                      <p className="text-gray-300">{selectedStep.action}</p>
                    </div>
                    {selectedStep.toolName && (
                      <div>
                        <p className="text-xs text-gray-500 mb-1">Tool</p>
                        <p className="text-yellow-400">{selectedStep.toolName}</p>
                      </div>
                    )}
                    {selectedStep.toolInput && (
                      <div>
                        <p className="text-xs text-gray-500 mb-1">Input</p>
                        <pre className="bg-dark-900 border border-dark-700 rounded-lg p-3 text-xs text-gray-400 overflow-auto max-h-40 whitespace-pre-wrap">
                          {selectedStep.toolInput}
                        </pre>
                      </div>
                    )}
                    {selectedStep.toolOutput && (
                      <div>
                        <p className="text-xs text-gray-500 mb-1">Output</p>
                        <pre className="bg-dark-900 border border-dark-700 rounded-lg p-3 text-xs text-gray-400 overflow-auto max-h-60 whitespace-pre-wrap">
                          {selectedStep.toolOutput}
                        </pre>
                      </div>
                    )}
                    <div className="flex gap-4">
                      {selectedStep.latencyMs > 0 && (
                        <div>
                          <p className="text-xs text-gray-500 mb-1">Latency</p>
                          <p className="text-gray-300">{selectedStep.latencyMs}ms</p>
                        </div>
                      )}
                      {selectedStep.tokenCount > 0 && (
                        <div>
                          <p className="text-xs text-gray-500 mb-1">Tokens</p>
                          <p className="text-gray-300">{selectedStep.tokenCount}</p>
                        </div>
                      )}
                    </div>
                  </div>
                </div>
              ) : (
                <div className="card text-center text-gray-600 text-sm py-12">
                  <p>Select a step to view details</p>
                </div>
              )}
            </div>
          </div>
        </>
      )}

      {traces.length === 0 && !loading && !error && (
        <div className="text-center py-16 text-gray-500">
          <HiOutlineViewfinderCircle className="w-16 h-16 mx-auto mb-4 opacity-30" />
          <p className="text-lg">No trace loaded</p>
          <p className="text-sm mt-1">
            Enter a Query ID from the chat interface to inspect the reasoning chain
          </p>
        </div>
      )}
    </div>
  );
}
