import { parseNonnegativeInt } from './teamData.js';
export function calculateStandings(teams, matches) {
  const table = new Map(teams.map(team => [String(team.id), { id: team.id, teamId: team.id, name: team.name, shortName: team.shortName, logo: team.logo, group: team.group, played: 0, won: 0, drawn: 0, lost: 0, goalsFor: 0, goalsAgainst: 0, goalDifference: 0, points: 0 }]));
  const seen = new Set();
  for (const match of matches) {
    if (match.status !== 'finished' || seen.has(match.id)) continue;
    const home = table.get(String(match.homeTeamId)), away = table.get(String(match.awayTeamId));
    const hs = parseNonnegativeInt(match.homeScore), as = parseNonnegativeInt(match.awayScore);
    // Current demo standings only count matches between distinct teams of the same group.
    if (!home || !away || home === away || !home.group || home.group !== away.group || hs === null || as === null) continue;
    seen.add(match.id);
    home.played++; away.played++;
    home.goalsFor += hs; home.goalsAgainst += as;
    away.goalsFor += as; away.goalsAgainst += hs;
    if (hs > as) { home.won++; away.lost++; home.points += 3; }
    else if (hs < as) { away.won++; home.lost++; away.points += 3; }
    else { home.drawn++; away.drawn++; home.points++; away.points++; }
    home.goalDifference = home.goalsFor - home.goalsAgainst;
    away.goalDifference = away.goalsFor - away.goalsAgainst;
  }
  return [...table.values()].sort((a, b) => b.points - a.points || b.goalDifference - a.goalDifference || b.goalsFor - a.goalsFor || a.name.localeCompare(b.name, 'vi'));
}
export const getTeam = (teams, id) => teams.find(team => String(team.id) === String(id));
export const getNextMatch = matches => matches.find(m => m.status === 'live') || matches.filter(m => m.status === 'scheduled' && new Date(m.kickoff).getTime() >= Date.now()).sort((a, b) => new Date(a.kickoff) - new Date(b.kickoff))[0];
