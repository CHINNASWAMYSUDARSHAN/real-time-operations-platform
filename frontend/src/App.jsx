
import React, { useEffect, useState } from 'react';
import {
  Activity,
  Wifi,
  WifiOff,
  AlertTriangle,
  Cpu,
  RefreshCw,
  CheckCircle
} from 'lucide-react';

// Local development and cloud deployment configuration
const API =
  import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api';

const WS_URL =
  import.meta.env.VITE_WS_URL || 'ws://localhost:8080/ws/updates';

// Convert backend timestamps into valid JavaScript dates.
// Render normally uses UTC. LocalDateTime values from the
// backend do not contain a timezone, so append Z to indicate UTC.
function parseBackendTimestamp(timestamp) {
  if (!timestamp) return null;

  let value = timestamp;

  if (
    typeof value === 'string' &&
    !/(Z|[+-]\d{2}:\d{2})$/i.test(value)
  ) {
    value = `${value}Z`;
  }

  const date = new Date(value);

  if (Number.isNaN(date.getTime())) {
    return null;
  }

  return date;
}

// Format date and time in Indian Standard Time
function formatIST(timestamp) {
  const date = parseBackendTimestamp(timestamp);

  if (!date) return '—';

  return date.toLocaleString('en-IN', {
    timeZone: 'Asia/Kolkata',
    day: '2-digit',
    month: 'short',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
    hour12: true
  });
}

// Format time only in Indian Standard Time
function formatISTTime(timestamp) {
  const date = parseBackendTimestamp(timestamp);

  if (!date) return '—';

  return date.toLocaleTimeString('en-IN', {
    timeZone: 'Asia/Kolkata',
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
    hour12: true
  });
}

// Common API request function
async function request(path, options = {}) {
  const response = await fetch(API + path, {
    headers: {
      'Content-Type': 'application/json',
      ...options.headers
    },
    ...options
  });

  const data = await response.json().catch(() => ({}));

  if (!response.ok) {
    throw new Error(data.error || `Request failed: ${response.status}`);
  }

  return data;
}

export default function App() {
  const [devices, setDevices] = useState([]);
  const [events, setEvents] = useState([]);
  const [incidents, setIncidents] = useState([]);
  const [rules, setRules] = useState([]);
  const [stats, setStats] = useState({});

  const [connected, setConnected] = useState(false);
  const [error, setError] = useState('');

  const [deviceId, setDeviceId] = useState('DEVICE_101');
  const [deviceName, setDeviceName] = useState('Temperature Sensor 101');

  const [ruleName, setRuleName] = useState('High temperature');
  const [threshold, setThreshold] = useState(50);

  // Load dashboard data
  async function load() {
    try {
      const [d, e, i, r, s] = await Promise.all([
        request('/devices'),
        request('/events'),
        request('/incidents'),
        request('/rules'),
        request('/stats')
      ]);

      setDevices(d);
      setEvents(e);
      setIncidents(i);
      setRules(r);
      setStats(s);
      setError('');
    } catch (err) {
      setError(err.message);
    }
  }

  // Initial load and polling fallback
  useEffect(() => {
    load();

    const timer = setInterval(load, 5000);

    return () => clearInterval(timer);
  }, []);

  // WebSocket connection with automatic reconnection
  useEffect(() => {
    let ws;
    let reconnectTimer;
    let isUnmounted = false;

    function connect() {
      if (isUnmounted) return;

      try {
        ws = new WebSocket(WS_URL);

        ws.onopen = () => {
          if (!isUnmounted) {
            setConnected(true);
          }
        };

        ws.onmessage = () => {
          if (!isUnmounted) {
            load();
          }
        };

        ws.onerror = () => {
          setConnected(false);
        };

        ws.onclose = () => {
          setConnected(false);

          if (!isUnmounted) {
            reconnectTimer = setTimeout(connect, 5000);
          }
        };
      } catch (err) {
        setConnected(false);

        if (!isUnmounted) {
          reconnectTimer = setTimeout(connect, 5000);
        }
      }
    }

    connect();

    return () => {
      isUnmounted = true;
      clearTimeout(reconnectTimer);

      if (ws) {
        ws.onclose = null;
        ws.close();
      }
    };
  }, []);

  // Register a device
  async function register(e) {
    e.preventDefault();

    try {
      await request('/devices', {
        method: 'POST',
        body: JSON.stringify({
          deviceId,
          name: deviceName,
          location: 'Bengaluru'
        })
      });

      await load();
      setError('');
    } catch (err) {
      setError(err.message);
    }
  }

  // Create a temperature rule
  async function addRule(e) {
    e.preventDefault();

    try {
      await request('/rules', {
        method: 'POST',
        body: JSON.stringify({
          name: ruleName,
          eventType: 'TEMPERATURE',
          threshold: Number(threshold),
          enabled: true
        })
      });

      await load();
      setError('');
    } catch (err) {
      setError(err.message);
    }
  }

  // Acknowledge or resolve an incident
  async function action(id, what) {
    try {
      await request(`/incidents/${id}/${what}`, {
        method: 'PATCH'
      });

      await load();
      setError('');
    } catch (err) {
      setError(err.message);
    }
  }

  return (
    <main className="shell">

      <header>
        <div>
          <div className="eyebrow">APPSCRIP · FDE ASSIGNMENT</div>
          <h1>Operations Command Center</h1>
          <p>Real-time device monitoring and incident management</p>
        </div>

        <div className={'connection ' + (connected ? 'online' : 'offline')}>
          {connected ? <Wifi size={17} /> : <WifiOff size={17} />}
          {connected ? 'Live connection' : 'Reconnecting'}
        </div>
      </header>

      {error && (
        <div className="error">
          {error} — Check that the backend and MySQL are running.
        </div>
      )}

      <section className="stats">
        <Stat
          label="Total devices"
          value={stats.totalDevices ?? 0}
          icon={<Cpu />}
        />

        <Stat
          label="Online devices"
          value={stats.onlineDevices ?? 0}
          icon={<Wifi />}
        />

        <Stat
          label="Offline devices"
          value={stats.offlineDevices ?? 0}
          icon={<WifiOff />}
        />

        <Stat
          label="Active incidents"
          value={stats.activeIncidents ?? 0}
          icon={<AlertTriangle />}
        />
      </section>

      <section className="columns">

        {/* Devices */}
        <div className="panel">
          <div className="panelhead">
            <h2>Devices</h2>

            <button className="small" onClick={load}>
              <RefreshCw size={14} /> Refresh
            </button>
          </div>

          <form className="inlineform" onSubmit={register}>
            <input
              value={deviceId}
              onChange={e => setDeviceId(e.target.value)}
              placeholder="Device ID"
              required
            />

            <input
              value={deviceName}
              onChange={e => setDeviceName(e.target.value)}
              placeholder="Device name"
            />

            <button>Add device</button>
          </form>

          <div className="tablewrap">
            <table>
              <thead>
                <tr>
                  <th>Device</th>
                  <th>Location</th>
                  <th>Last seen</th>
                  <th>Status</th>
                </tr>
              </thead>

              <tbody>
                {devices.map(d => (
                  <tr key={d.id}>
                    <td>
                      <b>{d.deviceId}</b>
                      <small>{d.name}</small>
                    </td>

                    <td>{d.location}</td>

                    <td>
                      {formatIST(d.lastSeenAt)}
                    </td>

                    <td>
                      <span className={'pill ' + d.status.toLowerCase()}>
                        {d.status}
                      </span>
                    </td>
                  </tr>
                ))}

                {!devices.length && (
                  <tr>
                    <td colSpan="4" className="empty">
                      No devices registered yet. Add a device above.
                    </td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>
        </div>

        {/* Rules */}
        <div className="panel">
          <div className="panelhead">
            <h2>Rule configuration</h2>
            <Activity size={18} />
          </div>

          <form className="ruleform" onSubmit={addRule}>
            <label>
              Rule name

              <input
                value={ruleName}
                onChange={e => setRuleName(e.target.value)}
                required
              />
            </label>

            <label>
              Temperature threshold (°C)

              <input
                type="number"
                value={threshold}
                onChange={e => setThreshold(e.target.value)}
                required
              />
            </label>

            <button>Create temperature rule</button>
          </form>

          {rules.map(r => (
            <div className="ruleitem" key={r.id}>
              <b>{r.name}</b>
              <span>
                {r.eventType} · threshold {r.threshold ?? '—'}
              </span>
            </div>
          ))}

          {!rules.length && (
            <p className="muted">No rules created yet.</p>
          )}
        </div>
      </section>

      <section className="columns">

        {/* Incidents */}
        <div className="panel">
          <div className="panelhead">
            <h2>Incidents</h2>
            <span className="muted">Latest 100</span>
          </div>

          {incidents.map(i => (
            <div className="incident" key={i.id}>
              <div className="incidenticon">
                <AlertTriangle size={18} />
              </div>

              <div className="incidentbody">
                <b>{i.title}</b>
                <p>{i.details}</p>

                <small>
                  {i.deviceId} · {formatIST(i.createdAt)}
                </small>
              </div>

              <div className="incidentactions">
                <span className={'pill ' + i.status.toLowerCase()}>
                  {i.status}
                </span>

                {i.status === 'OPEN' && (
                  <button
                    className="small"
                    onClick={() => action(i.id, 'acknowledge')}
                  >
                    Acknowledge
                  </button>
                )}

                {i.status !== 'RESOLVED' && (
                  <button
                    className="small secondary"
                    onClick={() => action(i.id, 'resolve')}
                  >
                    Resolve
                  </button>
                )}
              </div>
            </div>
          ))}

          {!incidents.length && (
            <p className="empty">
              No incidents. Create a temperature rule and send a high reading
              using the simulator.
            </p>
          )}
        </div>

        {/* Events */}
        <div className="panel">
          <div className="panelhead">
            <h2>Recent events</h2>
            <span className="muted">Latest 100</span>
          </div>

          {events.slice(0, 12).map(e => (
            <div className="event" key={e.id}>
              <span className="dot" />

              <div>
                <b>{e.eventType}</b>
                <small>{e.deviceId} · {e.eventId}</small>
              </div>

              <time>
                {formatISTTime(e.eventTimestamp)}
              </time>
            </div>
          ))}

          {!events.length && (
            <p className="empty">No events received yet.</p>
          )}
        </div>
      </section>

      <footer>
        Appscrip Operations Platform · Demo prototype

        <span>
          <CheckCircle size={14} /> API polling fallback enabled
        </span>
      </footer>

    </main>
  );
}

// Dashboard statistics component
function Stat({ label, value, icon }) {
  return (
    <div className="stat">
      <div className="staticon">{icon}</div>

      <div>
        <small>{label}</small>
        <strong>{value}</strong>
      </div>
    </div>
  );
}
