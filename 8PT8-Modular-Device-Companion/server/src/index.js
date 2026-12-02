const express = require('express');
const { Pool } = require('pg');
const crypto = require('crypto');

const app = express();
app.use(express.json({ limit: '32kb' }));
app.use((req, res, next) => {
  // Require HTTPS in production (Render terminates TLS before the app).
  if (process.env.NODE_ENV === 'production' && req.headers['x-forwarded-proto'] !== 'https') {
    return res.status(400).json({ error: 'HTTPS required' });
  }
  next();
});

const pool = new Pool({
  connectionString: process.env.DATABASE_URL,
  ssl: process.env.DATABASE_URL && !process.env.DATABASE_URL.includes('localhost')
    ? { rejectUnauthorized: false } : false
});
const tokenHash = (v) => crypto.createHash('sha256').update(v).digest('hex');
const makeToken = () => crypto.randomBytes(32).toString('hex');

async function init() {
  await pool.query(`
    CREATE TABLE IF NOT EXISTS devices (
      id TEXT PRIMARY KEY,
      name TEXT NOT NULL,
      token_hash TEXT NOT NULL,
      paired_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
      last_seen TIMESTAMPTZ
    );
    CREATE TABLE IF NOT EXISTS locations (
      id BIGSERIAL PRIMARY KEY,
      device_id TEXT NOT NULL REFERENCES devices(id) ON DELETE CASCADE,
      latitude DOUBLE PRECISION NOT NULL,
      longitude DOUBLE PRECISION NOT NULL,
      accuracy DOUBLE PRECISION,
      recorded_at TIMESTAMPTZ NOT NULL,
      received_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
    );
    CREATE INDEX IF NOT EXISTS locations_device_time_idx
      ON locations(device_id, recorded_at DESC);
  `);
}

function bearer(req) {
  const h = req.headers.authorization || '';
  return h.startsWith('Bearer ') ? h.slice(7) : '';
}
function requireAdmin(req, res, next) {
  const expected = process.env.TOKEN_SECRET || '';
  if (!expected || !crypto.timingSafeEqual(
    Buffer.from(tokenHash(bearer(req))), Buffer.from(tokenHash(expected))
  )) return res.status(401).json({ error: 'Unauthorized' });
  next();
}
async function requireDevice(req, res, next) {
  try {
    const token = bearer(req);
    if (!token) return res.status(401).json({ error: 'Missing device token' });
    const result = await pool.query('SELECT id FROM devices WHERE token_hash=$1', [tokenHash(token)]);
    if (!result.rowCount) return res.status(401).json({ error: 'Invalid device token' });
    req.deviceId = result.rows[0].id;
    next();
  } catch (e) { next(e); }
}

app.get('/health', (_req, res) => res.json({ ok: true, service: '8PT8 location API' }));

app.post('/api/pair', async (req, res, next) => {
  try {
    const supplied = String(req.body.pairingCode || '');
    const expected = String(process.env.PAIRING_CODE || '');
    if (!expected || supplied.length !== expected.length ||
        !crypto.timingSafeEqual(Buffer.from(supplied), Buffer.from(expected))) {
      return res.status(401).json({ error: 'Invalid pairing code' });
    }
    const id = crypto.randomUUID();
    const token = makeToken();
    const name = String(req.body.deviceName || '8PT8 device').slice(0, 80);
    await pool.query('INSERT INTO devices(id,name,token_hash) VALUES($1,$2,$3)',
      [id, name, tokenHash(token)]);
    // Pairing code is rotated manually by changing the Render environment variable.
    res.json({ deviceId: id, token });
  } catch (e) { next(e); }
});

app.post('/api/location', requireDevice, async (req, res, next) => {
  try {
    const { latitude, longitude, accuracy, recordedAt } = req.body;
    if (!Number.isFinite(latitude) || !Number.isFinite(longitude) ||
        latitude < -90 || latitude > 90 || longitude < -180 || longitude > 180) {
      return res.status(400).json({ error: 'Invalid coordinates' });
    }
    const time = recordedAt ? new Date(recordedAt) : new Date();
    if (Number.isNaN(time.getTime())) return res.status(400).json({ error: 'Invalid recordedAt' });
    await pool.query(
      'INSERT INTO locations(device_id,latitude,longitude,accuracy,recorded_at) VALUES($1,$2,$3,$4,$5)',
      [req.deviceId, latitude, longitude, Number.isFinite(accuracy) ? accuracy : null, time]
    );
    await pool.query('UPDATE devices SET last_seen=NOW() WHERE id=$1', [req.deviceId]);
    res.json({ ok: true });
  } catch (e) { next(e); }
});

app.get('/api/devices', requireAdmin, async (_req, res, next) => {
  try {
    const q = await pool.query(`
      SELECT d.id,d.name,d.paired_at,d.last_seen,
        l.latitude,l.longitude,l.accuracy,l.recorded_at
      FROM devices d LEFT JOIN LATERAL (
        SELECT latitude,longitude,accuracy,recorded_at
        FROM locations WHERE device_id=d.id ORDER BY recorded_at DESC LIMIT 1
      ) l ON true ORDER BY d.paired_at DESC
    `);
    res.json({ devices: q.rows });
  } catch (e) { next(e); }
});

app.get('/api/devices/:id/locations', requireAdmin, async (req, res, next) => {
  try {
    const q = await pool.query(
      'SELECT latitude,longitude,accuracy,recorded_at,received_at FROM locations WHERE device_id=$1 ORDER BY recorded_at DESC LIMIT 500',
      [req.params.id]
    );
    res.json({ locations: q.rows });
  } catch (e) { next(e); }
});

app.use((err, _req, res, _next) => {
  console.error(err);
  res.status(500).json({ error: 'Internal server error' });
});

const port = Number(process.env.PORT || 10000);
init().then(() => app.listen(port, () => console.log(`8PT8 API listening on ${port}`)))
  .catch(e => { console.error('Database initialization failed', e); process.exit(1); });
