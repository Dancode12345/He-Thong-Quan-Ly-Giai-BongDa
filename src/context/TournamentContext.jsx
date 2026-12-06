import { createContext, useContext, useEffect, useMemo, useState } from 'react';
import { initialTournamentData } from '../data/mockData';
import { calculateStandings, getNextMatch } from '../utils/standings';
import { mergeBackendData, logoPath, slugify, normalizeName, parseNonnegativeInt, validateMatchResult } from '../utils/teamData';

const STORAGE_KEY = 'tnhssv-football-portal';
const TournamentContext = createContext(null);
const API_BASE = (import.meta.env.VITE_API_BASE_URL || '').replace(/\/$/, '');
const readStoredData = () => {
  try {
    const saved = JSON.parse(localStorage.getItem(STORAGE_KEY) || 'null');
    if (saved && Array.isArray(saved.teams) && Array.isArray(saved.matches) && Array.isArray(saved.news) && Array.isArray(saved.regulations) && saved.tournament) {
      return { ...saved, teams: saved.teams.map(team => ({ ...team, logo: logoPath(team.logo), players: Array.isArray(team.players) ? team.players : [] })) };
    }
  } catch (error) { console.warn('Không đọc được dữ liệu trình duyệt:', error.message); }
  return initialTournamentData;
};
const makeId = prefix => `${prefix}-${globalThis.crypto?.randomUUID?.() || `${Date.now()}-${Math.random().toString(36).slice(2)}`}`;

export function TournamentProvider({ children }) {
  const [data, setData] = useState(readStoredData);
  const [loading, setLoading] = useState(true);
  const [backendError, setBackendError] = useState('');
  const [storageError, setStorageError] = useState('');
  useEffect(() => {
    const controller = new AbortController();
    let active = true;
    const timeout = setTimeout(() => controller.abort(), 7000);
    async function fetchTeams() {
      try {
        const response = await fetch(`${API_BASE}/api/teams`, { signal: controller.signal });
        if (!response.ok) throw new Error(`API ${response.status}`);
        const result = await response.json();
        if (!Array.isArray(result.teams)) throw new Error('API trả về dữ liệu không hợp lệ');
        // Validate before enqueueing state update (errors in a React updater escape this try/catch).
        mergeBackendData({ teams: [], matches: [] }, result.teams);
        if (active) { setData(current => mergeBackendData(current, result.teams)); setBackendError(''); }
      } catch (error) {
        if (active) { setBackendError('Chưa kết nối được API đội bóng. Đang hiển thị dữ liệu mẫu hoặc dữ liệu lưu trên trình duyệt.'); console.warn(error.message); }
      } finally { clearTimeout(timeout); if (active) setLoading(false); }
    }
    fetchTeams();
    return () => { active = false; clearTimeout(timeout); controller.abort(); };
  }, []);
  useEffect(() => {
    try { localStorage.setItem(STORAGE_KEY, JSON.stringify(data)); setStorageError(''); }
    catch { setStorageError('Không lưu được dữ liệu demo trên trình duyệt.'); }
  }, [data]);
  const standings = useMemo(() => calculateStandings(data.teams, data.matches), [data.teams, data.matches]);
  const nextMatch = useMemo(() => getNextMatch(data.matches), [data.matches]);
  const updateMatch = (matchId, payload) => {
    const valid = validateMatchResult(payload);
    if (!valid.ok || !data.matches.some(m => m.id === matchId)) return valid.ok ? { ok: false, error: 'Không tìm thấy trận.' } : valid;
    setData(current => ({ ...current, matches: current.matches.map(m => m.id === matchId ? { ...m, ...valid.value } : m) }));
    return { ok: true };
  };
  const addNews = article => {
    const title = article.title.trim(), content = article.content.trim();
    if (!title || !content) return { ok: false, error: 'Vui lòng nhập tiêu đề và nội dung.' };
    setData(current => ({ ...current, news: [{ ...article, id: makeId('n'), title, content, category: 'BTC', createdAt: new Date().toISOString().slice(0, 10) }, ...current.news] }));
    return { ok: true };
  };
  const addTeam = team => {
    const id = slugify(team.shortName), name = team.name.trim(), shortName = team.shortName.trim().toUpperCase();
    if (!id || !name) return { ok: false, error: 'Vui lòng nhập tên và mã đội hợp lệ.' };
    if (data.teams.some(t => t.id === id || normalizeName(t.name) === normalizeName(name))) return { ok: false, error: 'Tên hoặc mã đội đã tồn tại.' };
    setData(current => ({ ...current, teams: [...current.teams, { ...team, id, name, shortName, logo: logoPath(team.logo), group: team.group || 'A', color: team.color || '#17A964', players: [] }] }));
    return { ok: true };
  };
  const addPlayer = (teamId, player) => {
    const team = data.teams.find(t => t.id === teamId);
    const number = parseNonnegativeInt(player.number);
    if (!team || !player.name.trim() || !player.position.trim() || number === null || number < 1 || number > 99) return { ok: false, error: 'Chọn đội, nhập tên, vị trí và số áo từ 1 đến 99.' };
    if (team.players.some(p => Number(p.number) === number)) return { ok: false, error: 'Số áo đã được sử dụng trong đội.' };
    setData(current => ({ ...current, teams: current.teams.map(t => t.id === teamId ? { ...t, players: [...t.players, { id: makeId('p'), name: player.name.trim(), number, position: player.position.trim(), goals: 0, assists: 0 }] } : t) }));
    return { ok: true };
  };
  const updatePlayerStats = (teamId, playerId, stats) => {
    const goals = parseNonnegativeInt(stats.goals), assists = parseNonnegativeInt(stats.assists);
    if (goals === null || assists === null) return;
    setData(current => ({ ...current, teams: current.teams.map(t => t.id === teamId ? { ...t, players: t.players.map(p => p.id === playerId ? { ...p, goals, assists } : p) } : t) }));
  };
  const resetData = () => { if (window.confirm('Khôi phục dữ liệu mẫu sẽ bỏ các chỉnh sửa demo lưu trong trình duyệt. Tiếp tục?')) setData(initialTournamentData); };
  const value = { data, loading, backendError, storageError, standings, nextMatch, updateMatch, addNews, addTeam, addPlayer, updatePlayerStats, resetData };
  return <TournamentContext.Provider value={value}>{children}</TournamentContext.Provider>;
}
export const useTournament = () => {
  const context = useContext(TournamentContext);
  if (!context) throw new Error('useTournament must be used inside TournamentProvider');
  return context;
};
