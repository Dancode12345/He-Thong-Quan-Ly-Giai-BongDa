import TeamCard from '../components/TeamCard';
import { useTournament } from '../context/TournamentContext';
import { LEGACY_BACKUP_KEY, LEGACY_STORAGE_KEY } from '../utils/tournamentStorage';

export default function Teams() {
  const { data, loading, backendError } = useTournament();
  const teams = data.teams;
  const migration = data.legacyMigration;
  const exportLegacy = () => {
    try {
      const raw = localStorage.getItem(LEGACY_BACKUP_KEY) || localStorage.getItem(LEGACY_STORAGE_KEY);
      if (!raw) { window.alert('Không tìm thấy dữ liệu giải cũ trên trình duyệt.'); return; }
      const url = URL.createObjectURL(new Blob([raw], { type: 'application/json' }));
      const link = document.createElement('a');
      link.href = url;
      link.download = 'du-lieu-giai-cu.json';
      link.click();
      setTimeout(() => URL.revokeObjectURL(url), 1000);
    } catch { window.alert('Không thể đọc bản sao lưu từ trình duyệt.'); }
  };
  return (
    <main className="mx-auto max-w-7xl px-4 py-10 lg:px-6">
      <p className="text-sm font-black uppercase text-pitch">Danh sách đội bóng</p>
      <h1 className="text-4xl font-black text-navypro">Các đội tham gia giải</h1>
      {loading && <p className="mt-6 text-slate-500">Đang đồng bộ danh sách đội bóng...</p>}
      {backendError && <p role="status" className="mt-6 rounded-lg bg-amber-50 p-4 text-amber-900">{backendError}</p>}
      {import.meta.env.DEV && migration && (migration.otherCompetition || migration.excludedTeams || migration.excludedMatches) ? (
        <div className="mt-4 rounded border border-slate-200 bg-white p-3 text-sm text-slate-600">
          Đã tách {migration.excludedTeams} đội và {migration.excludedMatches} trận không thuộc danh sách đang sử dụng. Dữ liệu trước khi chuyển đổi được giữ riêng trên trình duyệt.
          <button type="button" onClick={exportLegacy} className="ml-2 font-bold text-pitch underline">Tải dữ liệu cũ</button>
        </div>
      ) : null}
      <p className="mt-4 text-slate-600">Tổng số câu lạc bộ: {teams.length}</p>
      <div className="mt-8 grid gap-5 sm:grid-cols-2 lg:grid-cols-4">
        {teams.map(team => <TeamCard key={team.id} team={team} />)}
      </div>
      {!loading && teams.length === 0 && <p className="mt-6">Chưa có câu lạc bộ nào.</p>}
    </main>
  );
}
