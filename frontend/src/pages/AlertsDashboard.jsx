import { useState, useEffect } from 'react';
import { alertAPI } from '../api';
import {
  HiOutlineBellAlert,
  HiOutlinePlusCircle,
  HiOutlineXMark,
  HiOutlineExclamationTriangle,
} from 'react-icons/hi2';

export default function AlertsDashboard() {
  const [rules, setRules] = useState([]);
  const [alerts, setAlerts] = useState([]);
  const [loading, setLoading] = useState(true);
  const [showCreate, setShowCreate] = useState(false);
  const [newRule, setNewRule] = useState({
    name: '',
    description: '',
    keyword: '',
    sentiment: '',
    ticker: '',
  });

  const fetchData = async () => {
    try {
      const [rulesRes, alertsRes] = await Promise.all([
        alertAPI.getRules(),
        alertAPI.getAlerts(),
      ]);
      setRules(rulesRes.data);
      setAlerts(alertsRes.data);
    } catch (err) {
      console.error('Failed to fetch alerts:', err);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchData();
  }, []);

  const handleCreate = async (e) => {
    e.preventDefault();
    try {
      await alertAPI.createRule({
        name: newRule.name,
        description: newRule.description,
        condition: {
          keyword: newRule.keyword,
          sentiment: newRule.sentiment,
          ticker: newRule.ticker,
        },
      });
      setShowCreate(false);
      setNewRule({ name: '', description: '', keyword: '', sentiment: '', ticker: '' });
      fetchData();
    } catch (err) {
      console.error('Failed to create rule:', err);
    }
  };

  return (
    <div className="p-8">
      <div className="flex items-center justify-between mb-8">
        <div>
          <h1 className="text-2xl font-bold text-gray-100">Alerts Dashboard</h1>
          <p className="text-gray-500 mt-1">
            Monitor watchlist rules and triggered alerts
          </p>
        </div>
        <button
          onClick={() => setShowCreate(true)}
          className="btn-primary flex items-center gap-2"
        >
          <HiOutlinePlusCircle className="w-5 h-5" />
          New Rule
        </button>
      </div>

      {loading ? (
        <div className="flex justify-center py-12">
          <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-primary-400" />
        </div>
      ) : (
        <div className="grid grid-cols-1 lg:grid-cols-2 gap-8">
          {/* Watchlist Rules */}
          <div>
            <h2 className="text-lg font-semibold text-gray-200 mb-4">
              Watchlist Rules
            </h2>
            {rules.length === 0 ? (
              <div className="card text-center text-gray-500 py-12">
                <HiOutlineBellAlert className="w-12 h-12 mx-auto mb-3 opacity-30" />
                <p>No rules created yet</p>
                <p className="text-sm mt-1">
                  Create a rule to get alerts when conditions match
                </p>
              </div>
            ) : (
              <div className="space-y-3">
                {rules.map((rule) => (
                  <div
                    key={rule.id}
                    className="card flex items-start justify-between"
                  >
                    <div className="flex-1">
                      <div className="flex items-center gap-2 mb-1">
                        <h3 className="text-sm font-medium text-gray-200">
                          {rule.name}
                        </h3>
                        <span
                          className={
                            rule.active ? 'badge-success' : 'badge-pending'
                          }
                        >
                          {rule.active ? 'Active' : 'Inactive'}
                        </span>
                      </div>
                      {rule.description && (
                        <p className="text-xs text-gray-500 mb-2">
                          {rule.description}
                        </p>
                      )}
                      <div className="flex gap-2 flex-wrap">
                        {rule.condition?.keyword && (
                          <span className="text-xs bg-dark-700 text-gray-400 px-2 py-0.5 rounded">
                            Keyword: {rule.condition.keyword}
                          </span>
                        )}
                        {rule.condition?.sentiment && (
                          <span className="text-xs bg-dark-700 text-gray-400 px-2 py-0.5 rounded">
                            Sentiment: {rule.condition.sentiment}
                          </span>
                        )}
                        {rule.condition?.ticker && (
                          <span className="text-xs bg-dark-700 text-gray-400 px-2 py-0.5 rounded">
                            Ticker: {rule.condition.ticker}
                          </span>
                        )}
                      </div>
                    </div>
                  </div>
                ))}
              </div>
            )}
          </div>

          {/* Triggered Alerts Feed */}
          <div>
            <h2 className="text-lg font-semibold text-gray-200 mb-4">
              Triggered Alerts
            </h2>
            {alerts.length === 0 ? (
              <div className="card text-center text-gray-500 py-12">
                <HiOutlineExclamationTriangle className="w-12 h-12 mx-auto mb-3 opacity-30" />
                <p>No alerts triggered yet</p>
                <p className="text-sm mt-1">
                  Alerts will appear here when rules are matched
                </p>
              </div>
            ) : (
              <div className="space-y-3">
                {alerts.map((alert) => (
                  <div
                    key={alert.id}
                    className={`card border-l-4 ${
                      alert.read ? 'border-l-dark-600' : 'border-l-red-500'
                    }`}
                  >
                    <div className="flex items-center justify-between mb-2">
                      <div className="flex items-center gap-2">
                        <HiOutlineExclamationTriangle
                          className={`w-4 h-4 ${
                            alert.read ? 'text-gray-500' : 'text-red-400'
                          }`}
                        />
                        <span className="text-sm font-medium text-gray-200">
                          Alert Triggered
                        </span>
                      </div>
                      <span className="text-xs text-gray-500">
                        {new Date(alert.triggeredAt).toLocaleString()}
                      </span>
                    </div>
                    <div className="space-y-1">
                      {alert.evidence?.keyword && (
                        <p className="text-xs text-gray-400">
                          <span className="text-gray-500">Keyword: </span>
                          {alert.evidence.keyword}
                        </p>
                      )}
                      {alert.evidence?.ticker && (
                        <p className="text-xs text-gray-400">
                          <span className="text-gray-500">Ticker: </span>
                          {alert.evidence.ticker}
                        </p>
                      )}
                      {alert.evidence?.matchType && (
                        <p className="text-xs text-gray-400">
                          <span className="text-gray-500">Match: </span>
                          {alert.evidence.matchType}
                        </p>
                      )}
                    </div>
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>
      )}

      {/* Create Rule Modal */}
      {showCreate && (
        <div className="fixed inset-0 bg-black/60 backdrop-blur-sm flex items-center justify-center z-50 p-4">
          <div className="bg-dark-800 border border-dark-700 rounded-xl w-full max-w-md">
            <div className="flex items-center justify-between p-6 border-b border-dark-700">
              <h3 className="text-lg font-semibold text-gray-100">
                Create Alert Rule
              </h3>
              <button
                onClick={() => setShowCreate(false)}
                className="p-2 text-gray-400 hover:text-gray-200 rounded-lg hover:bg-dark-700"
              >
                <HiOutlineXMark className="w-5 h-5" />
              </button>
            </div>

            <form onSubmit={handleCreate} className="p-6 space-y-4">
              <div>
                <label className="block text-sm font-medium text-gray-400 mb-1">
                  Rule Name
                </label>
                <input
                  type="text"
                  value={newRule.name}
                  onChange={(e) =>
                    setNewRule({ ...newRule, name: e.target.value })
                  }
                  className="input-field"
                  placeholder="e.g. Liquidity Risk + Negative News"
                  required
                />
              </div>

              <div>
                <label className="block text-sm font-medium text-gray-400 mb-1">
                  Description
                </label>
                <textarea
                  value={newRule.description}
                  onChange={(e) =>
                    setNewRule({ ...newRule, description: e.target.value })
                  }
                  className="input-field"
                  rows={2}
                  placeholder="Describe when this alert should fire"
                />
              </div>

              <div>
                <label className="block text-sm font-medium text-gray-400 mb-1">
                  Keyword to Watch
                </label>
                <input
                  type="text"
                  value={newRule.keyword}
                  onChange={(e) =>
                    setNewRule({ ...newRule, keyword: e.target.value })
                  }
                  className="input-field"
                  placeholder="e.g. liquidity risk"
                  required
                />
              </div>

              <div className="grid grid-cols-2 gap-4">
                <div>
                  <label className="block text-sm font-medium text-gray-400 mb-1">
                    Sentiment Filter
                  </label>
                  <select
                    value={newRule.sentiment}
                    onChange={(e) =>
                      setNewRule({ ...newRule, sentiment: e.target.value })
                    }
                    className="input-field"
                  >
                    <option value="">Any</option>
                    <option value="NEGATIVE">Negative</option>
                    <option value="POSITIVE">Positive</option>
                    <option value="NEUTRAL">Neutral</option>
                  </select>
                </div>
                <div>
                  <label className="block text-sm font-medium text-gray-400 mb-1">
                    Ticker
                  </label>
                  <input
                    type="text"
                    value={newRule.ticker}
                    onChange={(e) =>
                      setNewRule({
                        ...newRule,
                        ticker: e.target.value.toUpperCase(),
                      })
                    }
                    className="input-field"
                    placeholder="e.g. AAPL"
                  />
                </div>
              </div>

              <div className="flex gap-3 pt-2">
                <button type="submit" className="btn-primary flex-1">
                  Create Rule
                </button>
                <button
                  type="button"
                  onClick={() => setShowCreate(false)}
                  className="btn-secondary flex-1"
                >
                  Cancel
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
