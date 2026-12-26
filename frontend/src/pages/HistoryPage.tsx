import { useEffect, useState } from 'react';
import { Download, Eye, Search, Trash2 } from 'lucide-react';
import { Link } from 'react-router-dom';
import { api } from '../api/client';
import type { ScanAnalysis } from '../types';

export function HistoryPage() {
  const [analyses, setAnalyses] = useState<ScanAnalysis[]>([]);
  const [query, setQuery] = useState('');
  const [riskLevel, setRiskLevel] = useState('');
  const [reviewStatus, setReviewStatus] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const load = async () => {
    setLoading(true);
    try {
      const data = await api.getAnalyses({ q: query, riskLevel, reviewStatus });
      setAnalyses(data);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to load history');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
  }, [riskLevel, reviewStatus]);

  const handleDelete = async (id: number) => {
    if (!confirm('Delete this scan analysis record?')) return;
    try {
      await api.deleteAnalysis(id);
      setAnalyses((prev) => prev.filter((a) => a.id !== id));
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Delete failed');
    }
  };

  return (
    <div>
      <h1 style={{ margin: '0 0 0.25rem', fontSize: '1.6rem' }}>Scan Analysis History</h1>
      <p style={{ margin: '0 0 1.5rem', color: '#64748b' }}>
        Search diagnostic records, filter by risk or clinical review status, and export PDF reports.
      </p>

      {error && <div className="alert alert-error">{error}</div>}

      <div className="card" style={{ marginBottom: '1.25rem' }}>
        <div style={{ display: 'flex', gap: '0.75rem', flexWrap: 'wrap', alignItems: 'center' }}>
          <div style={{ flex: '1 1 240px', display: 'flex', gap: '0.5rem' }}>
            <input
              className="input"
              placeholder="Search by patient name, code, or prediction..."
              value={query}
              onChange={(e) => setQuery(e.target.value)}
              onKeyDown={(e) => e.key === 'Enter' && load()}
            />
            <button className="btn btn-primary" onClick={load}>
              <Search size={16} />
              Search
            </button>
          </div>
          <select className="select" style={{ width: '160px' }} value={riskLevel} onChange={(e) => setRiskLevel(e.target.value)}>
            <option value="">All Risk Levels</option>
            <option value="HIGH">HIGH</option>
            <option value="MODERATE">MODERATE</option>
            <option value="LOW">LOW</option>
          </select>
          <select className="select" style={{ width: '185px' }} value={reviewStatus} onChange={(e) => setReviewStatus(e.target.value)}>
            <option value="">All Review States</option>
            <option value="PENDING_REVIEW">PENDING_REVIEW</option>
            <option value="AUTO_CLEARED">AUTO_CLEARED</option>
            <option value="CONFIRMED">CONFIRMED</option>
            <option value="OVERRIDDEN">OVERRIDDEN</option>
          </select>
        </div>
      </div>

      <div className="card">
        {loading ? (
          <div>Loading scan history...</div>
        ) : analyses.length === 0 ? (
          <div style={{ color: '#64748b' }}>No matching scan analyses found.</div>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>ID</th>
                  <th>Patient</th>
                  <th>File</th>
                  <th>Prediction</th>
                  <th>Confidence</th>
                  <th>Risk</th>
                  <th>Status</th>
                  <th>Date</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {analyses.map((item) => (
                  <tr key={item.id}>
                    <td>#{item.id}</td>
                    <td>
                      <div style={{ fontWeight: 600 }}>{item.patientName}</div>
                      <div style={{ fontSize: '0.78rem', color: '#64748b' }}>{item.patientCode}</div>
                    </td>
                    <td style={{ maxWidth: '160px', overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
                      {item.originalFilename}
                    </td>
                    <td>
                      <span
                        className={`badge ${
                          item.prediction.toLowerCase().includes('tumor') ? 'badge-danger' : 'badge-success'
                        }`}
                      >
                        {item.prediction}
                      </span>
                    </td>
                    <td>{item.confidence.toFixed(1)}%</td>
                    <td>
                      <span
                        className={`badge ${
                          item.riskLevel === 'HIGH'
                            ? 'badge-danger'
                            : item.riskLevel === 'MODERATE'
                            ? 'badge-warning'
                            : 'badge-success'
                        }`}
                      >
                        {item.riskLevel}
                      </span>
                    </td>
                    <td>
                      <span className="badge badge-neutral">{item.reviewStatus}</span>
                    </td>
                    <td style={{ fontSize: '0.82rem', color: '#64748b' }}>
                      {new Date(item.analyzedAt).toLocaleString()}
                    </td>
                    <td>
                      <div style={{ display: 'flex', gap: '0.4rem' }}>
                        <Link to={`/reports/${item.id}`} className="btn btn-secondary" style={{ padding: '0.35rem 0.6rem' }} title="View Report">
                          <Eye size={15} />
                        </Link>
                        <button
                          className="btn btn-secondary"
                          style={{ padding: '0.35rem 0.6rem' }}
                          onClick={() => api.downloadPdfReport(item.id)}
                          title="Download PDF"
                        >
                          <Download size={15} />
                        </button>
                        <button
                          className="btn btn-danger"
                          style={{ padding: '0.35rem 0.6rem' }}
                          onClick={() => handleDelete(item.id)}
                          title="Delete"
                        >
                          <Trash2 size={15} />
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}

