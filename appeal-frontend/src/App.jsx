import React, { useState, useEffect } from 'react';
import './styles.css';

const STATUS_LABEL = {
  OPEN: 'Open',
  AWAITING_CUSTOMER: 'Awaiting customer',
  CLOSED: 'Closed',
};

function fmt(ts) {
  if (!ts) return '—';
  return new Date(ts).toLocaleString();
}

function App() {
  const [appeals, setAppeals] = useState([]);
  const [selected, setSelected] = useState(null);
  const [responseText, setResponseText] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    fetchAppeals();
    const interval = setInterval(fetchAppeals, 30000);
    return () => clearInterval(interval);
  }, []);

  async function fetchAppeals() {
    try {
      const res = await fetch('/appeals');
      if (!res.ok) throw new Error(`HTTP ${res.status}`);
      const data = await res.json();
      setAppeals(data);
      setError(null);
    } catch (err) {
      setError(`Could not load appeals: ${err.message}`);
    } finally {
      setLoading(false);
    }
  }

  async function handleRespond() {
    if (!selected || !responseText.trim()) return;
    setSubmitting(true);
    try {
      const res = await fetch(`/appeals/${selected.id}/respond`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ response: responseText }),
      });
      if (!res.ok) throw new Error(`HTTP ${res.status}`);
      const updated = await res.json();

      setAppeals((prev) => prev.map((a) => (a.id === updated.id ? updated : a)));
      setSelected(updated);
      setResponseText('');
      setError(null);
    } catch (err) {
      setError(`Could not post response: ${err.message}`);
    } finally {
      setSubmitting(false);
    }
  }

  if (loading) {
    return <div className="container"><p>Loading appeals…</p></div>;
  }

  return (
    <div className="container">
      <h1>Appeals</h1>
      {error && <div className="error-banner">{error}</div>}

      {!selected && (
        <>
          {appeals.length === 0 && (
            <p>No appeals in the staff queue yet. New submissions appear after the sync job runs.</p>
          )}
          <div className="appeals-grid">
            {appeals.map((a) => (
              <div
                key={a.id}
                className={`appeal-card ${a.status.toLowerCase().replace(/_/g, '-')}`}
                onClick={() => { setSelected(a); setResponseText(''); }}
              >
                <h3>{a.subject}</h3>
                <p><strong>Customer:</strong> {a.customerName}</p>
                <p><strong>Status:</strong> {STATUS_LABEL[a.status] || a.status}</p>
                <p><strong>Last updated:</strong> {fmt(a.lastUpdated)}</p>
              </div>
            ))}
          </div>
        </>
      )}

      {selected && (
        <div className="detail-panel">
          <h2>{selected.subject}</h2>
          <p><strong>Appeal ID:</strong> {selected.id}</p>
          <p><strong>Customer:</strong> {selected.customerName}</p>
          <p><strong>Submitted:</strong> {fmt(selected.submittedAt)}</p>
          <p><strong>Status:</strong> {STATUS_LABEL[selected.status] || selected.status}</p>

          <div className="message-box">
            <h3>Customer message</h3>
            <p>{selected.message}</p>
          </div>

          {selected.officerResponse && (
            <div className="message-box">
              <h3>Officer response</h3>
              <p>{selected.officerResponse}</p>
              <p><em>Sent {fmt(selected.respondedAt)}</em></p>
            </div>
          )}

          {selected.status === 'CLOSED' && (
            <div className="close-reason">
              <p><strong>Closed:</strong> {fmt(selected.closedAt)}</p>
              <p><em>{selected.closeReason}</em></p>
            </div>
          )}

          {selected.status !== 'CLOSED' && (
            <div className="response-form">
              <h3>Respond to customer</h3>
              <textarea
                value={responseText}
                onChange={(e) => setResponseText(e.target.value)}
                placeholder="Type your response…"
                rows="4"
              />
              <button onClick={handleRespond} disabled={!responseText.trim() || submitting}>
                {submitting ? 'Sending…' : 'Send response'}
              </button>
            </div>
          )}

          <button className="back-button" onClick={() => setSelected(null)}>
            Back to list
          </button>
        </div>
      )}
    </div>
  );
}

export default App;
