import { logoPath, mergeBackendData, slugify } from './teamData.js';

// The previous React portal reused one storage key across two different competitions.
export const STORAGE_KEY = 'khanh-hoa-football-portal:v2';
export const LEGACY_STORAGE_KEY = 'tnhssv-football-portal';
export const LEGACY_BACKUP_KEY = 'khanh-hoa-football-portal:legacy-backup:v1';
const OLD_TEAMS = new Map([
  ['k23', 'khoa-23'], ['k24', 'khoa-24'], ['k15', 'khoa-15'],
  ['k22', 'khoa-22'], ['csv', 'cuu-sinh-vien'], ['lq10-11', 'lq-10-11'],
  ['k8', 'khoa-8'], ['k25', 'khoa-25'], ['fcthanhnien', 'fc-thanh-nien'],
  ['fcquaden', 'fc-qua-den'], ['ftn', 'fc-thanh-nien'], ['fqd', 'fc-qua-den']
]);
export function isTournamentSnapshot(value) {
  return !!value && typeof value.tournament?.name === 'string' && ['teams','matches','news','regulations'].every(key => Array.isArray(value[key])) && value.teams.every(t => t && typeof t.id === 'string' && typeof t.name === 'string');
}
const isOldTeam = team => OLD_TEAMS.get(slugify(team.id)) === slugify(team.name) || OLD_TEAMS.get(slugify(team.shortName)) === slugify(team.name);
const cleanTeams = teams => teams.map(team => ({ ...team, logo: logoPath(team.logo), players: Array.isArray(team.players) ? team.players : [] }));
export function migrateTournamentData(saved, initial) {
  if (!isTournamentSnapshot(saved)) return initial;
  const sameTournament = slugify(saved.tournament.name) === slugify(initial.tournament.name);
  const currentIds = new Set(initial.teams.map(team => team.id));
  const currentNames = new Set(initial.teams.map(team => slugify(team.name)));
  const candidates = cleanTeams(saved.teams).filter(team => !isOldTeam(team) && (sameTournament || currentIds.has(team.id) || currentNames.has(slugify(team.name))));
  // Match only valid teams in this competition. Old fixtures are retained in the separate backup.
  const available = new Set([...candidates, ...initial.teams].map(team => String(team.id)));
  const fixtures = saved.matches.filter(match => available.has(String(match.homeTeamId)) && available.has(String(match.awayTeamId)) && match.homeTeamId !== match.awayTeamId);
  const excluded = saved.teams.length - candidates.length;
  const excludedMatches = saved.matches.length - fixtures.length;
  const base = sameTournament ? saved : initial;
  const active = mergeBackendData({ ...base, teams: candidates, matches: fixtures.length || (sameTournament && !excludedMatches) ? fixtures : initial.matches }, initial.teams);
  // Same-competition custom teams and player edits are preserved. Legacy news and rules stay in backup.
  return { ...active, tournament: sameTournament ? saved.tournament : initial.tournament, legacyMigration: { excludedTeams: excluded, excludedMatches, otherCompetition: !sameTournament } };
}
export function readTournamentStorage(storage, initial) {
  const current = JSON.parse(storage.getItem(STORAGE_KEY) || 'null');
  if (isTournamentSnapshot(current) && slugify(current.tournament.name) === slugify(initial.tournament.name)) {
    return { ...current, teams: cleanTeams(current.teams) };
  }
  const raw = storage.getItem(LEGACY_STORAGE_KEY);
  if (!raw) return initial;
  const saved = JSON.parse(raw);
  if (!isTournamentSnapshot(saved)) return initial;
  // Never overwrite the old key. Keep a second immutable backup where storage quota permits.
  try { if (storage.getItem(LEGACY_BACKUP_KEY) === null) storage.setItem(LEGACY_BACKUP_KEY, raw); } catch { /* The old key remains untouched. */ }
  return migrateTournamentData(saved, initial);
}
