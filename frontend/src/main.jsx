import React, { useEffect, useMemo, useState } from 'react';
import { createRoot } from 'react-dom/client';
import './styles.css';

const API_BASE = import.meta.env.VITE_API_BASE_URL ?? '';
const TOKEN_KEY = 'inventory_dashboard_token';
const USER_KEY = 'inventory_dashboard_user';

function api(path, token, options = {}) {
  const headers = {
    ...(options.body ? { 'Content-Type': 'application/json' } : {}),
    ...(token ? { Authorization: `Bearer ${token}` } : {}),
    ...options.headers
  };

  return fetch(`${API_BASE}${path}`, { ...options, headers }).then(async (response) => {
    if (!response.ok) {
      let message = 'Unable to complete the request.';
      try {
        const error = await response.json();
        message = error.message || message;
      } catch {
        message = response.statusText || message;
      }
      throw new Error(message);
    }
    return response.json();
  });
}

function App() {
  const [token, setToken] = useState(() => localStorage.getItem(TOKEN_KEY) || '');
  const [username, setUsername] = useState(() => localStorage.getItem(USER_KEY) || '');
  const [route, setRoute] = useState(() => window.location.pathname);

  useEffect(() => {
    const onPopState = () => setRoute(window.location.pathname);
    window.addEventListener('popstate', onPopState);
    return () => window.removeEventListener('popstate', onPopState);
  }, []);

  const navigate = (path) => {
    window.history.pushState({}, '', path);
    setRoute(path);
  };

  const onLogin = (auth) => {
    localStorage.setItem(TOKEN_KEY, auth.token);
    localStorage.setItem(USER_KEY, auth.username);
    setToken(auth.token);
    setUsername(auth.username);
    navigate('/dashboard');
  };

  const onLogout = () => {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(USER_KEY);
    setToken('');
    setUsername('');
    navigate('/login');
  };

  if (!token) {
    return <LoginPage onLogin={onLogin} />;
  }

  const activeRoute = '/dashboard';

  return (
    <Shell route={activeRoute} username={username} navigate={navigate} onLogout={onLogout}>
      <DashboardPage token={token} />
    </Shell>
  );
}

function LoginPage({ onLogin }) {
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const submit = async (event) => {
    event.preventDefault();
    setError('');
    setLoading(true);
    try {
      const auth = await api('/api/auth/login', '', {
        method: 'POST',
        body: JSON.stringify({ username, password })
      });
      onLogin(auth);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  return (
    <main className="login-page">
      <form className="login-panel" onSubmit={submit}>
        <div>
          <p className="eyebrow">QuessCorp inventory desk</p>
          <h1>Operations login</h1>
          <p className="login-copy">Review stock movement activity across warehouses.</p>
        </div>
        <label>
          Username
          <input value={username} onChange={(event) => setUsername(event.target.value)} autoComplete="username" />
        </label>
        <label>
          Password
          <input
            value={password}
            onChange={(event) => setPassword(event.target.value)}
            type="password"
            autoComplete="current-password"
          />
        </label>
        {error && <p className="error">{error}</p>}
        <button className="primary-button" disabled={loading} type="submit">
          {loading ? 'Checking access...' : 'Continue'}
        </button>
      </form>
    </main>
  );
}

function Shell({ children, route, username, navigate, onLogout }) {
  return (
    <div className="app-shell">
      <aside className="sidebar">
        <div className="brand">
          <span className="brand-mark">QC</span>
          <div>
            <strong>Inventory</strong>
            <span>Warehouse ledger</span>
          </div>
        </div>
        <nav>
          <button className={route === '/dashboard' ? 'active' : ''} onClick={() => navigate('/dashboard')}>
            Movements
          </button>
        </nav>
        <div className="sidebar-footer">
          <span>Signed in as {username}</span>
          <button onClick={onLogout}>Logout</button>
        </div>
      </aside>
      <div className="content-area">{children}</div>
    </div>
  );
}

function DashboardPage({ token }) {
  const [summary, setSummary] = useState(null);
  const [movements, setMovements] = useState(null);
  const [filters, setFilters] = useState({ search: '', movementType: '', warehouse: '' });
  const [page, setPage] = useState(0);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);
  const [reloadKey, setReloadKey] = useState(0);

  useEffect(() => {
    api('/api/movements/summary', token)
      .then(setSummary)
      .catch((err) => setError(err.message));
  }, [token, reloadKey]);

  useEffect(() => {
    const controller = new AbortController();
    const params = new URLSearchParams({ page: String(page), size: '20' });
    if (filters.search.trim()) params.set('search', filters.search.trim());
    if (filters.movementType) params.set('movementType', filters.movementType);
    if (filters.warehouse) params.set('warehouse', filters.warehouse);

    setLoading(true);
    setError('');
    fetch(`${API_BASE}/api/movements?${params.toString()}`, {
      signal: controller.signal,
      headers: { Authorization: `Bearer ${token}` }
    })
      .then(async (response) => {
        if (!response.ok) throw new Error(response.statusText || 'Movement records could not be loaded.');
        return response.json();
      })
      .then(setMovements)
      .catch((err) => {
        if (err.name !== 'AbortError') setError(err.message);
      })
      .finally(() => setLoading(false));

    return () => controller.abort();
  }, [filters, page, token, reloadKey]);

  const updateFilter = (key, value) => {
    setFilters((current) => ({ ...current, [key]: value }));
    setPage(0);
  };

  const onImported = (result) => {
    setSummary(result.summary);
    setPage(0);
    setReloadKey((current) => current + 1);
  };

  return (
    <main className="page">
      <header className="page-header">
        <div>
          <p className="eyebrow">Daily movement register</p>
          <h1>Warehouse activity</h1>
        </div>
      </header>

      <UploadPanel token={token} onImported={onImported} />
      <SummaryGrid summary={summary} />

      <section className="toolbar" aria-label="Movement filters">
        <label>
          Find movement
          <input
            placeholder="Movement ID or SKU"
            value={filters.search}
            onChange={(event) => updateFilter('search', event.target.value)}
          />
        </label>
        <label>
          Direction
          <select value={filters.movementType} onChange={(event) => updateFilter('movementType', event.target.value)}>
            <option value="">All</option>
            <option value="IN">IN</option>
            <option value="OUT">OUT</option>
          </select>
        </label>
        <label>
          Site
          <select value={filters.warehouse} onChange={(event) => updateFilter('warehouse', event.target.value)}>
            <option value="">All</option>
            <option value="WH-NORTH">WH-NORTH</option>
            <option value="WH-SOUTH">WH-SOUTH</option>
            <option value="WH-EAST">WH-EAST</option>
            <option value="WH-WEST">WH-WEST</option>
          </select>
        </label>
      </section>

      {error && <p className="error">{error}</p>}
      <MovementTable movements={movements} loading={loading} page={page} setPage={setPage} />
    </main>
  );
}

function UploadPanel({ token, onImported }) {
  const [file, setFile] = useState(null);
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');
  const [uploading, setUploading] = useState(false);

  const submit = async (event) => {
    event.preventDefault();
    setMessage('');
    setError('');

    if (!file) {
      setError('Choose a movements JSON file first.');
      return;
    }

    const formData = new FormData();
    formData.append('file', file);
    setUploading(true);

    try {
      const response = await fetch(`${API_BASE}/api/movements/import`, {
        method: 'POST',
        headers: { Authorization: `Bearer ${token}` },
        body: formData
      });

      if (!response.ok) {
        let text = 'The file could not be imported.';
        try {
          const body = await response.json();
          text = body.message || text;
        } catch {
          text = response.statusText || text;
        }
        throw new Error(text);
      }

      const result = await response.json();
      setMessage(`${result.importedRecords.toLocaleString()} movement entries imported.`);
      setFile(null);
      event.target.reset();
      onImported(result);
    } catch (err) {
      setError(err.message);
    } finally {
      setUploading(false);
    }
  };

  return (
    <section className="upload-panel">
      <div>
        <p className="eyebrow">Data import</p>
        <h2>Upload movement JSON</h2>
        <p>Select the movement export file to refresh the ledger.</p>
      </div>
      <form onSubmit={submit}>
        <input
          type="file"
          accept="application/json,.json"
          onChange={(event) => setFile(event.target.files?.[0] || null)}
        />
        <button className="primary-button" disabled={uploading} type="submit">
          {uploading ? 'Importing...' : 'Import file'}
        </button>
      </form>
      {message && <p className="success">{message}</p>}
      {error && <p className="error">{error}</p>}
    </section>
  );
}

function SummaryGrid({ summary }) {
  const cards = useMemo(() => {
    const data = summary || {
      totalMovements: 0,
      totalInQuantity: 0,
      totalOutQuantity: 0,
      netQuantity: 0
    };
    return [
      ['Ledger entries', data.totalMovements],
      ['Received units', data.totalInQuantity],
      ['Issued units', data.totalOutQuantity],
      ['Net position', data.netQuantity]
    ];
  }, [summary]);

  return (
    <section className="summary-grid" aria-label="Movement summary">
      {cards.map(([label, value]) => (
        <article className="metric-card" key={label}>
          <span>{label}</span>
          <strong>{Number(value).toLocaleString()}</strong>
        </article>
      ))}
    </section>
  );
}

function MovementTable({ movements, loading, page, setPage }) {
  const rows = movements?.content || [];
  const totalPages = movements?.totalPages || 1;

  return (
    <section className="table-section">
      <div className="table-header">
        <h2>Movement ledger</h2>
        <span>{loading ? 'Refreshing...' : `${movements?.totalElements?.toLocaleString() || 0} entries`}</span>
      </div>
      <div className="table-wrap">
        <table>
          <thead>
            <tr>
              <th>ID</th>
              <th>Timestamp</th>
              <th>SKU</th>
              <th>Direction</th>
              <th>Quantity</th>
              <th>Site</th>
            </tr>
          </thead>
          <tbody>
            {rows.map((movement) => (
              <tr key={movement.id}>
                <td>{movement.id}</td>
                <td>{new Date(movement.timestamp).toLocaleString()}</td>
                <td>{movement.sku}</td>
                <td>
                  <span className={`status ${movement.movementType.toLowerCase()}`}>{movement.movementType}</span>
                </td>
                <td>{movement.quantity.toLocaleString()}</td>
                <td>{movement.warehouse}</td>
              </tr>
            ))}
            {!loading && rows.length === 0 && (
              <tr>
                <td colSpan="6" className="empty">
                  No ledger entries match these filters.
                </td>
              </tr>
            )}
          </tbody>
        </table>
      </div>
      <div className="pagination">
        <button disabled={page === 0} onClick={() => setPage((current) => Math.max(current - 1, 0))}>
          Back
        </button>
        <span>
          {page + 1} / {totalPages}
        </span>
        <button disabled={page + 1 >= totalPages} onClick={() => setPage((current) => current + 1)}>
          Forward
        </button>
      </div>
    </section>
  );
}

createRoot(document.getElementById('root')).render(<App />);
