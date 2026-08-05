import React, { useState, useEffect } from 'react';
import './styles.css';

function App() {
  const [appeals, setAppeals] = useState([]);
  const [selectedAppeal, setSelectedAppeal] = useState(null);
  const [responseText, setResponseText] = useState('');

  useEffect(() => {
    fetchAppeals();
    const interval = setInterval(fetchAppeals, 30000); // refresh every 30 seconds
    return () => clearInterval(interval);
  }, []);

  const fetchAppeals = () => {
    fetch('/appeals')
      .then(res => res.json())
      .then(data => setAppeals(data))
      .catch(err => console.error('Failed to fetch appeals:', err));
  };

  const handleSelect = (appeal) => {
    setSelectedAppeal(appeal);
    setResponseText('');
  };

  const handleResponseSubmitterialResponse}} = await fetch(`/appeals/${selectedAppeal.id}/respond`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
        },
        body: JSON.stringify({ response: responseText }),
      });

      if (response.ok) {
        // Update the appeal in the list to reflect the new status
        setAppeals(prev =>
          prev.map(a =>
            a.id === selectedAppeal.id
              ? { ...a, status: 'AWAITING_CUSTOMER', officerResponse: responseText, respondedAt: new Date().toISOString() }
              : a
          )
        );
        setSelectedAppeal(null);
        setResponseText('');
      } else {
        alert('Failed to post response');
      }
    };

  if (!appeals.length) {
    return <div className="container">Loading appeals...</div>;
  }

  return (
    <div className="container">
      <h1>Council Appeals</h1>
      <div className="appeals-grid">
        {appeals.map(appeal => (
          <div
            key={appeal.id}
            className={`appeal-card ${appeal.status.toLowerCase().replace(/\s/g, '-')}`}
            onClick={() => handleSelect(appeal)}
          >
            <h3>{appeal.subject}</h3>
            <p><strong>Customer:</strong> {appeal.customerName}</p>
            <p><strong>Status:</strong> {appeal.status}</p>
            <p><strong>Last updated:</strong> {new Date(appeal.lastUpdated).toLocaleString()}</p>
          </div>
        ))}
      </div>

      {selectedAppeal && (
        <div className="detail-panel">
          <h2>Appeal Details</h2>
          <p><strong>ID:</strong> {selectedAppeal.id}</p>
          <p><strong>Customer:</strong> {selectedAppeal.customerName}</p>
          <p><strong>Subject:</strong> {selectedAppeal.subject}</p>
          <p><strong>Submitted:</strong> {new Date(selectedAppeal.submittedAt).toLocaleString()}</p>
          <p><strong>Status:</strong> {selectedAppeal.status}</p>

          {selectedAppeal.message && (
            <div className="message-box">
              <h3>Customer Message</h3>
              <p>{selectedAppeal.message}</p>
            </div>
          )}

          {selectedAppeal.officerResponse && (
            <div className="message-box">
              <h3>Your Response</h3>
              <p>{selectedAppeal.officerResponse}</p>
              <p><em>Sent: {new Date(selectedAppeal.respondedAt).toLocaleString()}</em></p>
            </div>
          )}

          {selectedAppeal.status === 'AWAITING_CUSTOMER' && (
            <div className="response-form">
              <h3>Respond to Customer</h3>
              <textarea
                value={responseText}
                onChange={(e) => setResponseText(e.target.value)}
                placeholder="Type your response here..."
                rows="4"
              />
              <button onClick={handleResponse} disabled=(!responseText.trim())>
                Send Response
              </button>
            </div>
          )}

          {selectedAppeal.status === 'CLOSED' && (
            <div className="close-reason">
              <p><strong>Closed:</strong> {new Date(selectedAppeal.closedAt).toLocaleString()}</p>
              <p><em>{selectedAppeal.closeReason}</em></p>
            </div>
          )}

          <button onClick={() => setSelectedAppeal(null)} className="back-button">
            Back to List
          </button>
        </div>
      )}
    </div>
  );
}

export default App;