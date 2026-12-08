-- Run once as database administrator on the existing database. Idempotent.
-- Does not create/drop tables or reset data. Privileged DB administrators can still alter the trigger.
IF DB_NAME() <> N'QL_GIAIBONGDA_KHANHHOA'
    THROW 50000, N'Select QL_GIAIBONGDA_KHANHHOA first.', 1;
IF OBJECT_ID(N'dbo.audit_logs',N'U') IS NULL
    THROW 50000, N'Create the original schema first.', 1;
EXEC(N'CREATE OR ALTER TRIGGER dbo.tr_audit_logs_append_only
ON dbo.audit_logs
INSTEAD OF UPDATE, DELETE
AS
BEGIN
    SET NOCOUNT ON;
    THROW 50010, N''Audit log is append-only.'', 1;
END;');
IF USER_ID(N'football_app') IS NOT NULL AND IS_ROLEMEMBER(N'db_owner',N'football_app')=0
    DENY UPDATE, DELETE, ALTER ON OBJECT::dbo.audit_logs TO football_app;
SELECT name,is_disabled FROM sys.triggers WHERE object_id=OBJECT_ID(N'dbo.tr_audit_logs_append_only');
GO
