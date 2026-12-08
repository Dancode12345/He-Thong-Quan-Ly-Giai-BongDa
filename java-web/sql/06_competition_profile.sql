-- Upgrade existing SQL Server schema without inserting, deleting or resetting data.
-- Run once as database owner; safe to repeat.
IF DB_NAME() <> N'QL_GIAIBONGDA_KHANHHOA' OR OBJECT_ID(N'dbo.seasons',N'U') IS NULL
    THROW 50000,N'Select the existing QL_GIAIBONGDA_KHANHHOA database.',1;
SET XACT_ABORT ON;
BEGIN TRY
BEGIN TRANSACTION;
IF COL_LENGTH(N'dbo.seasons',N'venue_text') IS NULL
    ALTER TABLE dbo.seasons ADD venue_text nvarchar(180) NULL;
IF COL_LENGTH(N'dbo.seasons',N'competition_profile') IS NULL
    ALTER TABLE dbo.seasons ADD competition_profile nvarchar(max) NULL;
IF COL_LENGTH(N'dbo.seasons',N'is_published') IS NULL
    ALTER TABLE dbo.seasons ADD is_published bit NULL;
IF COL_LENGTH(N'dbo.seasons',N'registration_online') IS NULL
    ALTER TABLE dbo.seasons ADD registration_online bit NOT NULL CONSTRAINT df_seasons_registration_online DEFAULT 0;
IF COL_LENGTH(N'dbo.seasons',N'is_demo') IS NULL
    ALTER TABLE dbo.seasons ADD is_demo bit NOT NULL CONSTRAINT df_seasons_is_demo DEFAULT 0;
IF OBJECT_ID(N'dbo.ck_seasons_profile_json',N'C') IS NULL
    EXEC(N'ALTER TABLE dbo.seasons WITH CHECK ADD CONSTRAINT ck_seasons_profile_json CHECK(competition_profile IS NULL OR ISJSON(competition_profile)=1)');
-- Replace the original single-column format check, not unrelated checks.
IF OBJECT_ID(N'dbo.ck_seasons_format_v2',N'C') IS NULL
BEGIN
    DECLARE @old sysname;
    SELECT @old=name FROM sys.check_constraints
    WHERE parent_object_id=OBJECT_ID(N'dbo.seasons')
      AND parent_column_id=COLUMNPROPERTY(OBJECT_ID(N'dbo.seasons'),N'format','ColumnId')
      AND definition LIKE N'%roundrobin%' AND definition LIKE N'%groups%' AND definition NOT LIKE N'%knockout%';
    -- Original schema uses a table-level CHECK; parent_column_id can be 0.
    IF @old IS NULL
      SELECT @old=name FROM sys.check_constraints
      WHERE parent_object_id=OBJECT_ID(N'dbo.seasons')
        AND definition LIKE N'%format%' AND definition LIKE N'%roundrobin%' AND definition LIKE N'%groups%' AND definition NOT LIKE N'%knockout%';
    IF @old IS NOT NULL
    BEGIN
        DECLARE @sql NVARCHAR(MAX);
        SET @sql = N'ALTER TABLE dbo.seasons DROP CONSTRAINT '
                   + QUOTENAME(@old);

        EXEC sys.sp_executesql @sql;
    END;
    ALTER TABLE dbo.seasons WITH CHECK ADD CONSTRAINT ck_seasons_format_v2
        CHECK(format IN ('roundrobin','groups','knockout','double_roundrobin'));
END;
COMMIT;
PRINT N'Competition profile schema ready. No demo data imported.';
END TRY
BEGIN CATCH
IF @@TRANCOUNT>0 ROLLBACK;
THROW;
END CATCH;
GO
