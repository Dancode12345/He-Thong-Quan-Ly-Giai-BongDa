import TeamCard from '../components/TeamCard';
import { useTournament } from '../context/TournamentContext';

export default function Teams() {
  const { data, loading, backendError } = useTournament();
  const teams = data.teams;
  return (
    <main className="mx-auto max-w-7xl px-4 py-10 lg:px-6">
      <p className="text-sm font-black uppercase text-pitch">Danh sách đội bóng</p>
      <h1 className="text-4xl font-black text-navypro">Các đội tham gia giải</h1>
      {loading && <p className="mt-6 text-slate-500">Đang đồng bộ danh sách đội bóng...</p>}
      {backendError && <p role="status" className="mt-6 rounded-lg bg-amber-50 p-4 text-amber-900">{backendError}</p>}
      <p className="mt-4 text-slate-600">Tổng số câu lạc bộ: {teams.length}</p>
      <div className="mt-8 grid gap-5 sm:grid-cols-2 lg:grid-cols-4">
        {teams.map(team => <TeamCard key={team.id} team={team} />)}
      </div>
      {!loading && teams.length === 0 && <p className="mt-6">Chưa có câu lạc bộ nào.</p>}
    </main>
  );
}
