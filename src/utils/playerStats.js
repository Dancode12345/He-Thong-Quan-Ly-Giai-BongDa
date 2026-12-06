import { normalizeName, parseNonnegativeInt } from './teamData.js';
export function getTopScorers(teams, matches) {
  const result = new Map();
  const seen = new Set();
  for (const match of matches) {
    if (!['live', 'finished'].includes(match.status) || (match.id != null && seen.has(match.id))) continue;
    if (match.id != null) seen.add(match.id);
    for (const scorer of Array.isArray(match.scorers) ? match.scorers : []) {
      const name = String(scorer.name ?? '').trim();
      const goals = parseNonnegativeInt(scorer.goals ?? 1);
      const team = teams.find(t => String(t.id) === String(scorer.teamId));
      if (!name || !team || !goals || scorer.goalType === 'OG' || name === 'Cầu thủ') continue;
      const key = JSON.stringify([team.id, scorer.playerId ?? normalizeName(name), scorer.playerId ? null : scorer.number ?? null]);
      const row = result.get(key) || { id: key, name, number: scorer.number ?? null, team: team.name, goals: 0, avatar: '⚽' };
      row.goals += goals;
      result.set(key, row);
    }
  }
  return [...result.values()].sort((a, b) => b.goals - a.goals || a.name.localeCompare(b.name, 'vi')).slice(0, 10);
}
export function getTopAssists(teams) {
  return teams.flatMap(t => (t.players || []).map(p => ({ id: `${t.id}:${p.id}`, name: p.name, number: p.number, position: p.position, team: t.name, assists: parseNonnegativeInt(p.assists) || 0 }))).filter(p => p.assists > 0).sort((a, b) => b.assists - a.assists || a.name.localeCompare(b.name, 'vi')).slice(0, 10);
}
