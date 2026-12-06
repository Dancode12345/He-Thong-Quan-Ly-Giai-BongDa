const express = require('express');
const cors = require('cors');
const { ready, all, close } = require('./database');
const app = express();
const PORT = Number(process.env.PORT || 5000);
const HOST = process.env.HOST || '127.0.0.1';

// Vite proxies requests during development. Enable cross-origin access only for known frontend origins.
const origins = (process.env.CORS_ORIGIN || '').split(',').map(s => s.trim()).filter(Boolean);
if (origins.length) app.use(cors({ origin: origins, methods: ['GET'] }));
app.disable('x-powered-by');
app.get(['/', '/api/health'], async (_req, res) => {
  try { await all('SELECT 1'); res.json({ status: 'ok', message: 'API GOALAZO đang hoạt động' }); }
  catch { res.status(503).json({ status: 'unavailable' }); }
});
app.get('/api/teams', async (_req, res) => {
  try {
    const teams = await all('SELECT id, public_id, short_name, name, group_name, logo, color FROM teams ORDER BY id');
    const players = await all('SELECT id, team_id, name, position, number FROM players ORDER BY team_id, number, id');
    const byTeam = new Map();
    for (const p of players) {
      if (!byTeam.has(p.team_id)) byTeam.set(p.team_id, []);
      byTeam.get(p.team_id).push({ id: `db-player-${p.id}`, name: p.name, position: p.position || '', number: p.number, goals: 0, assists: 0 });
    }
    res.json({ teams: teams.map(t => ({ id: t.public_id, dbId: t.id, shortName: t.short_name, name: t.name, group: t.group_name, logo: t.logo, color: t.color, players: byTeam.get(t.id) || [] })) });
  } catch (error) {
    console.error('GET /api/teams:', error.message);
    res.status(500).json({ error: 'Không thể tải danh sách đội bóng.' });
  }
});
app.use('/api', (_req, res) => res.status(404).json({ error: 'API không tồn tại.' }));
ready.then(() => {
  const server = app.listen(PORT, HOST, () => console.log(`API: http://${HOST}:${PORT}`));
  server.on('error', error => { console.error(error.message); process.exitCode = 1; close().catch(() => {}); });
  const shutdown = () => server.close(() => close().catch(console.error));
  process.once('SIGINT', shutdown);
  process.once('SIGTERM', shutdown);
}).catch(async error => {
  console.error('Không thể khởi tạo CSDL:', error.message);
  process.exitCode = 1;
  await close().catch(() => {});
});
