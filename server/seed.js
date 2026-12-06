const { ready, run, seedMissingTeams, close } = require('./database');
(async () => {
  try {
    await ready;
    await run('BEGIN IMMEDIATE');
    try {
      const inserted = await seedMissingTeams();
      await run('COMMIT');
      console.log(`Đã bổ sung ${inserted} đội mẫu còn thiếu. Không xóa đội/cầu thủ/trận đấu hiện có.`);
    } catch (error) {
      await run('ROLLBACK').catch(() => {});
      throw error;
    }
  } catch (error) {
    console.error(error.message);
    process.exitCode = 1;
  } finally { await close().catch(() => {}); }
})();
