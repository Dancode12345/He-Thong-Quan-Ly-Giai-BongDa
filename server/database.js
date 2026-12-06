const sqlite3 = require('sqlite3').verbose();
const path = require('node:path');
const dbPath = process.env.DB_PATH || path.resolve(__dirname, 'goalazo.db');
let db;
const opened = new Promise((resolve, reject) => { db = new sqlite3.Database(dbPath, err => err ? reject(err) : resolve()); });
const run = (sql, params = []) => new Promise((resolve, reject) => {
  db.run(sql, params, function (err) { if (err) reject(err); else resolve({ lastID: this.lastID, changes: this.changes }); });
});
const all = (sql, params = []) => new Promise((resolve, reject) => {
  db.all(sql, params, (err, rows) => err ? reject(err) : resolve(rows));
});
const close = () => new Promise((resolve, reject) => db.close(err => err ? reject(err) : resolve()));

// Stable public codes match the existing fixture identifiers. Numeric SQLite IDs are retained.
const teamsData = [
  ['pbnt', 'FC Phố Biển Nha Trang', 'A', '#17A964'],
  ['cat', 'FC Công An Tỉnh', 'A', '#22D3EE'],
  ['cru', 'FC Cam Ranh United', 'A', '#C7F92F'],
  ['nhf', 'FC Ninh Hòa FC', 'A', '#A855F7'],
  ['dk', 'FC Diên Khánh', 'A', '#EC4899'],
  ['vn', 'FC Vạn Ninh', 'B', '#10B981'],
  ['ts', 'FC Trường Sa', 'B', '#F59E0B'],
  ['svkh', 'FC Sinh Viên Khánh Hòa', 'B', '#2563EB'],
  ['ksy', 'FC Khách sạn Yasaka', 'B', '#DC2626'],
  ['xds1', 'FC Xây Dựng Số 1', 'B', '#7C3AED']
];
const nameKey = value => String(value ?? '').trim().normalize('NFC').toLowerCase().replace(/\s+/g, ' ');
const known = new Map(teamsData.map(team => [nameKey(team[1]), team]));

async function seedMissingTeams() {
  const rows = await all('SELECT id, name, public_id FROM teams');
  const ids = new Set(rows.map(row => row.public_id));
  const names = new Set(rows.map(row => nameKey(row.name)));
  let inserted = 0;
  for (const [code, name, group, color] of teamsData) {
    if (ids.has(code) || names.has(nameKey(name))) continue;
    await run('INSERT INTO teams (public_id, short_name, name, group_name, logo, color) VALUES (?, ?, ?, ?, ?, ?)', [code, code.toUpperCase(), name, group, `${code}.png`, color]);
    inserted++;
  }
  return inserted;
}

async function initialize() {
  await run('PRAGMA foreign_keys = ON');
  await run('PRAGMA busy_timeout = 5000');
  await run('BEGIN IMMEDIATE');
  try {
    await run(`CREATE TABLE IF NOT EXISTS users (id INTEGER PRIMARY KEY AUTOINCREMENT, username TEXT UNIQUE NOT NULL, password TEXT NOT NULL, role TEXT NOT NULL, name TEXT NOT NULL, email TEXT)`);
    await run(`CREATE TABLE IF NOT EXISTS teams (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, group_name TEXT, logo TEXT, color TEXT, public_id TEXT, short_name TEXT)`);
    // Add missing fields without rebuilding the table or invalidating foreign keys.
    const cols = new Set((await all('PRAGMA table_info(teams)')).map(col => col.name));
    for (const col of ['logo', 'color', 'public_id', 'short_name']) {
      if (!cols.has(col)) await run(`ALTER TABLE teams ADD COLUMN ${col} TEXT`);
    }
    const rows = await all('SELECT id, name, logo, color, public_id, short_name FROM teams ORDER BY id');
    const used = new Set();
    for (const row of rows) {
      if (row.public_id && String(row.public_id).trim()) {
        if (used.has(row.public_id)) throw new Error(`Duplicate public_id: ${row.public_id}`);
        used.add(row.public_id);
      }
    }
    for (const row of rows) {
      const team = known.get(nameKey(row.name));
      let code = row.public_id;
      if (!code || !String(code).trim()) {
        code = team && !used.has(team[0]) ? team[0] : `db-team-${row.id}`;
        if (used.has(code)) throw new Error(`Cannot allocate unique team code: ${code}`);
        used.add(code);
      }
      const shortName = row.short_name || (team ? team[0].toUpperCase() : `FC${row.id}`);
      const logo = row.logo || (team ? `${team[0]}.png` : null);
      const color = row.color || (team ? team[3] : '#17A964');
      if (code !== row.public_id || shortName !== row.short_name || logo !== row.logo || color !== row.color) {
        await run('UPDATE teams SET public_id = ?, short_name = ?, logo = ?, color = ? WHERE id = ?', [code, shortName, logo, color, row.id]);
      }
    }
    await run('CREATE UNIQUE INDEX IF NOT EXISTS teams_public_id_uq ON teams(public_id)');
    await run(`CREATE TABLE IF NOT EXISTS players (id INTEGER PRIMARY KEY AUTOINCREMENT, team_id INTEGER, name TEXT NOT NULL, position TEXT, number INTEGER, FOREIGN KEY(team_id) REFERENCES teams(id))`);
    await run(`CREATE TABLE IF NOT EXISTS matches (id INTEGER PRIMARY KEY AUTOINCREMENT, group_name TEXT, team1_id INTEGER, team2_id INTEGER, score1 INTEGER DEFAULT 0, score2 INTEGER DEFAULT 0, status TEXT DEFAULT 'CHUA_DA', match_date TEXT, venue TEXT, FOREIGN KEY(team1_id) REFERENCES teams(id), FOREIGN KEY(team2_id) REFERENCES teams(id))`);
    await run(`CREATE TABLE IF NOT EXISTS match_events (id INTEGER PRIMARY KEY AUTOINCREMENT, match_id INTEGER, player_id INTEGER, minute INTEGER, event_type TEXT, FOREIGN KEY(match_id) REFERENCES matches(id), FOREIGN KEY(player_id) REFERENCES players(id))`);
    await run(`CREATE TABLE IF NOT EXISTS articles (id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL, content TEXT NOT NULL, type TEXT, created_at TEXT DEFAULT CURRENT_TIMESTAMP)`);
    // Only seed automatically for an empty roster; never replace existing rows.
    if (rows.length === 0) await seedMissingTeams();
    await run('COMMIT');
  } catch (error) {
    await run('ROLLBACK').catch(() => {});
    throw error;
  }
  const issues = await all('PRAGMA foreign_key_check');
  if (issues.length) console.warn(`CSDL có ${issues.length} liên kết cũ không hợp lệ; cần đối soát, không tự xóa dữ liệu.`);
}
const ready = opened.then(initialize);
module.exports = { db, ready, run, all, close, seedMissingTeams };
