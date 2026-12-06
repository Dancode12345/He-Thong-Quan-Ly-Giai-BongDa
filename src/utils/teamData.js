export const DEFAULT_LOGO = '/LOGO_NEW/default.svg';
export const normalizeName = value => String(value ?? '').trim().normalize('NFC').toLowerCase().replace(/\s+/g, ' ');
export const slugify = value => normalizeName(value).normalize('NFD').replace(/[\u0300-\u036f]/g, '').replace(/đ/g, 'd').replace(/[^a-z0-9]+/g, '-').replace(/^-+|-+$/g, '');
export function logoPath(value) {
  const logo = String(value ?? '').trim();
  if (!logo || /(?:^|\/)default\.png$/i.test(logo)) return DEFAULT_LOGO;
  if (/^https?:\/\//i.test(logo) || /^\/(?!\/)/.test(logo)) return logo;
  return /^[a-z0-9_.-]+\.(png|jpg|jpeg|webp|svg)$/i.test(logo) ? `/LOGO_NEW/${logo}` : DEFAULT_LOGO;
}
export function normalizeBackendTeam(team) {
  if (!team || typeof team.id !== 'string' || !team.id.trim() || !String(team.name ?? '').trim()) throw new Error('Dữ liệu đội bóng từ API không hợp lệ');
  return { ...team, id: team.id.trim(), name: team.name.trim(), shortName: team.shortName || team.id.toUpperCase(), group: String(team.group || '').toUpperCase(), logo: logoPath(team.logo), color: team.color || '#17A964', players: Array.isArray(team.players) ? team.players : [] };
}
// This is a hybrid demo: preserve local-only edits/players while reconciling public IDs.
export function mergeBackendData(current, incoming) {
  const remote = incoming.map(normalizeBackendTeam);
  if (new Set(remote.map(t => t.id)).size !== remote.length) throw new Error('API trả về mã đội trùng nhau');
  const aliases = new Map();
  const consumed = new Set();
  const remoteIds = new Set(remote.map(t => t.id));
  const nameCounts = new Map();
  for (const t of remote) nameCounts.set(normalizeName(t.name), (nameCounts.get(normalizeName(t.name)) || 0) + 1);
  const teams = remote.map(team => {
    const locals = current.teams.filter(local => !consumed.has(local) && (String(local.id) === team.id || (!remoteIds.has(String(local.id)) && nameCounts.get(normalizeName(team.name)) === 1 && normalizeName(local.name) === normalizeName(team.name))));
    const players = new Map();
    for (const player of team.players) players.set(String(player.id), player);
    for (const local of locals) {
      consumed.add(local);
      if (local.id != null) aliases.set(String(local.id), team.id);
      for (const player of local.players || []) {
        const id = String(player.id);
        players.set(id, { ...(players.get(id) || {}), ...player });
      }
    }
    return { ...team, players: [...players.values()] };
  });
  for (const local of current.teams) if (!consumed.has(local)) teams.push(local);
  const remap = id => aliases.get(String(id)) ?? id;
  const matches = current.matches.map(match => ({ ...match, homeTeamId: remap(match.homeTeamId), awayTeamId: remap(match.awayTeamId), scorers: Array.isArray(match.scorers) ? match.scorers.map(s => ({ ...s, teamId: remap(s.teamId) })) : [], cards: Array.isArray(match.cards) ? match.cards.map(s => ({ ...s, teamId: remap(s.teamId) })) : [] }));
  return { ...current, teams, matches };
}
export function parseNonnegativeInt(value) {
  if (value === '' || !['number','string'].includes(typeof value) || (typeof value === 'string' && !/^\d+$/.test(value.trim()))) return null;
  const n = Number(value);
  return Number.isSafeInteger(n) && n >= 0 ? n : null;
}
export function validateMatchResult(payload) {
  const { status } = payload;
  if (!['scheduled', 'live', 'finished'].includes(status)) return { ok: false, error: 'Trạng thái trận không hợp lệ.' };
  const home = parseNonnegativeInt(payload.homeScore), away = parseNonnegativeInt(payload.awayScore);
  if (status === 'scheduled') return { ok: true, value: { status, homeScore: null, awayScore: null } };
  if (home === null || away === null) return { ok: false, error: 'Vui lòng nhập tỷ số hai đội bằng số nguyên không âm.' };
  return { ok: true, value: { status, homeScore: home, awayScore: away } };
}
