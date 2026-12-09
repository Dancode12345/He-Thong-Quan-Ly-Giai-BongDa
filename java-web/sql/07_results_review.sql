-- Upgrade the existing development database; safe to apply repeatedly.
-- Preserve historical scores and do not reset or seed data.
IF DB_NAME() <> N'QL_GIAIBONGDA_KHANHHOA' OR OBJECT_ID(N'dbo.match_reports',N'U') IS NULL
    THROW 50000,N'Select the existing QL_GIAIBONGDA_KHANHHOA database.',1;
SET XACT_ABORT ON;
BEGIN TRY
    BEGIN TRANSACTION;
    IF COL_LENGTH(N'dbo.match_reports',N'review_state') IS NULL
        ALTER TABLE dbo.match_reports ADD review_state NVARCHAR(20) NOT NULL CONSTRAINT df_report_review_state DEFAULT 'draft';
    IF COL_LENGTH(N'dbo.match_reports',N'proposed_home') IS NULL
        ALTER TABLE dbo.match_reports ADD proposed_home INT NULL;
    IF COL_LENGTH(N'dbo.match_reports',N'proposed_away') IS NULL
        ALTER TABLE dbo.match_reports ADD proposed_away INT NULL;
    IF COL_LENGTH(N'dbo.match_reports',N'proposed_type') IS NULL
        ALTER TABLE dbo.match_reports ADD proposed_type NVARCHAR(20) NULL;
    IF COL_LENGTH(N'dbo.match_reports',N'proposed_penalty_home') IS NULL
        ALTER TABLE dbo.match_reports ADD proposed_penalty_home TINYINT NULL;
    IF COL_LENGTH(N'dbo.match_reports',N'proposed_penalty_away') IS NULL
        ALTER TABLE dbo.match_reports ADD proposed_penalty_away TINYINT NULL;
    IF COL_LENGTH(N'dbo.match_reports',N'proposed_winner') IS NULL
        ALTER TABLE dbo.match_reports ADD proposed_winner BIGINT NULL;
    IF COL_LENGTH(N'dbo.match_reports',N'result_reason') IS NULL
        ALTER TABLE dbo.match_reports ADD result_reason NVARCHAR(1000) NULL;
    IF COL_LENGTH(N'dbo.match_reports',N'review_note') IS NULL
        ALTER TABLE dbo.match_reports ADD review_note NVARCHAR(1000) NULL;

    -- Compile after ALTER TABLE so a fresh database works in the same transaction.
    EXEC(N'UPDATE dbo.match_reports SET review_state=CASE
        WHEN is_locked=1 AND approved_at IS NOT NULL THEN ''approved''
        WHEN submitted_at IS NOT NULL THEN ''submitted'' ELSE ''draft'' END
        WHERE review_state=''draft'' AND (is_locked=1 OR submitted_at IS NOT NULL)');
    IF OBJECT_ID(N'dbo.ck_report_review_state',N'C') IS NULL
        EXEC(N'ALTER TABLE dbo.match_reports WITH CHECK ADD CONSTRAINT ck_report_review_state
            CHECK(review_state IN (''draft'',''submitted'',''returned'',''approved''))');

    IF OBJECT_ID(N'dbo.result_ban_served',N'U') IS NULL
        CREATE TABLE dbo.result_ban_served (
            case_id BIGINT NOT NULL REFERENCES dbo.disciplinary_cases(case_id),
            match_id BIGINT NOT NULL REFERENCES dbo.matches(match_id),
            CONSTRAINT pk_result_ban_served PRIMARY KEY(case_id,match_id)
        );
    IF OBJECT_ID(N'dbo.result_event_state',N'U') IS NULL
        CREATE TABLE dbo.result_event_state (
            event_id BIGINT NOT NULL PRIMARY KEY REFERENCES dbo.match_events(event_id),
            previous_state NVARCHAR(20) NOT NULL CHECK(previous_state IN ('on_field','bench'))
        );
    COMMIT;
    PRINT N'Result review schema ready. Historical scores preserved.';
END TRY
BEGIN CATCH
    IF @@TRANCOUNT>0 ROLLBACK;
    THROW;
END CATCH;
GO
