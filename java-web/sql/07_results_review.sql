-- Proposed migration. Run after 06 on a development DB; group leader reviews number 07.
USE [QL_GIAIBONGDA_KHANHHOA];
GO
SET XACT_ABORT ON;
BEGIN TRAN;
IF COL_LENGTH('dbo.match_reports','review_state') IS NULL
BEGIN
    ALTER TABLE dbo.match_reports ADD review_state NVARCHAR(20) NOT NULL CONSTRAINT df_report_review_state DEFAULT 'draft',
      proposed_home INT NULL, proposed_away INT NULL, proposed_type NVARCHAR(20) NULL,
      proposed_penalty_home TINYINT NULL, proposed_penalty_away TINYINT NULL,
      proposed_winner BIGINT NULL, result_reason NVARCHAR(1000) NULL, review_note NVARCHAR(1000) NULL;
END;
COMMIT;
GO
-- Backfill legacy review flags only, no changes to historical scores.
UPDATE dbo.match_reports SET review_state=CASE WHEN is_locked=1 AND approved_at IS NOT NULL THEN 'approved'
    WHEN submitted_at IS NOT NULL THEN 'submitted' ELSE 'draft' END
WHERE review_state='draft' AND (is_locked=1 OR submitted_at IS NOT NULL);
GO
IF OBJECT_ID('dbo.result_ban_served','U') IS NULL
CREATE TABLE dbo.result_ban_served (
 case_id BIGINT NOT NULL REFERENCES dbo.disciplinary_cases(case_id),
 match_id BIGINT NOT NULL REFERENCES dbo.matches(match_id),
 CONSTRAINT pk_result_ban_served PRIMARY KEY(case_id,match_id)
);
GO
-- No seed records, credentials, DELETE, DROP, or edits to 01_schema.sql.
IF OBJECT_ID('dbo.result_event_state','U') IS NULL
CREATE TABLE dbo.result_event_state (
 event_id BIGINT NOT NULL PRIMARY KEY REFERENCES dbo.match_events(event_id),
 previous_state NVARCHAR(20) NOT NULL CHECK(previous_state IN ('on_field','bench'))
);
GO
