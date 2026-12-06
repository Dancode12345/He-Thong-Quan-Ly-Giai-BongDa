-- SQL Server 2022 / T-SQL. Run in your own development database, never master.
-- Idempotent initialization of the v1 schema; does not alter existing tables.
IF DB_NAME() <> N'QL_GIAIBONGDA_KHANHHOA'
    THROW 50000, N'Select QL_GIAIBONGDA_KHANHHOA first.', 1;
SET ANSI_NULLS ON;
SET ANSI_PADDING ON;
SET ANSI_WARNINGS ON;
SET ARITHABORT ON;
SET CONCAT_NULL_YIELDS_NULL ON;
SET QUOTED_IDENTIFIER ON;
SET NUMERIC_ROUNDABORT OFF;
SET XACT_ABORT ON;
GO

IF DB_NAME() <> N'QL_GIAIBONGDA_KHANHHOA'
    THROW 50000, N'Select QL_GIAIBONGDA_KHANHHOA first.', 1;
IF OBJECT_ID(N'dbo.[competitions]',N'U') IS NULL
BEGIN
    CREATE TABLE dbo.[competitions] (
        [competition_id] BIGINT IDENTITY(1,1) PRIMARY KEY,
        [name] NVARCHAR(200) NOT NULL,
        [organizer] NVARCHAR(200) NOT NULL,
        [description] NVARCHAR(MAX) NULL,
        [created_at] DATETIME2(0) NOT NULL DEFAULT CURRENT_TIMESTAMP,
        CONSTRAINT uq_competition_name_org UNIQUE (name,organizer)
    );
END;
GO

IF DB_NAME() <> N'QL_GIAIBONGDA_KHANHHOA'
    THROW 50000, N'Select QL_GIAIBONGDA_KHANHHOA first.', 1;
IF OBJECT_ID(N'dbo.[seasons]',N'U') IS NULL
BEGIN
    CREATE TABLE dbo.[seasons] (
        [season_id] BIGINT IDENTITY(1,1) PRIMARY KEY,
        [competition_id] BIGINT NOT NULL,
        [name] NVARCHAR(120) NOT NULL,
        [start_date] DATE NOT NULL,
        [end_date] DATE NULL,
        [format] NVARCHAR(20) NOT NULL DEFAULT 'roundrobin',
        [players_per_side] TINYINT NOT NULL DEFAULT 11,
        [points_win] TINYINT NOT NULL DEFAULT 3,
        [points_draw] TINYINT NOT NULL DEFAULT 1,
        [points_loss] TINYINT NOT NULL DEFAULT 0,
        [tiebreak_rules] NVARCHAR(MAX) NULL,
        [status] NVARCHAR(20) NOT NULL DEFAULT 'draft',
        [registration_closed] BIT NOT NULL DEFAULT 0,
        CONSTRAINT uq_season_name UNIQUE (competition_id,name),
        CONSTRAINT uq_season_comp UNIQUE (season_id,competition_id),
        FOREIGN KEY(competition_id) REFERENCES dbo.[competitions](competition_id),
        CHECK(end_date IS NULL OR end_date >= start_date),
        CHECK(format IN ('roundrobin','groups')),
        CHECK(players_per_side BETWEEN 1 AND 11),
        CHECK(status IN ('draft','scheduled','ongoing','finished','cancelled')),
        CHECK ([tiebreak_rules] IS NULL OR ISJSON([tiebreak_rules], VALUE)=1)
    );
END;
GO

IF DB_NAME() <> N'QL_GIAIBONGDA_KHANHHOA'
    THROW 50000, N'Select QL_GIAIBONGDA_KHANHHOA first.', 1;
IF OBJECT_ID(N'dbo.[venues]',N'U') IS NULL
BEGIN
    CREATE TABLE dbo.[venues] (
        [venue_id] BIGINT IDENTITY(1,1) PRIMARY KEY,
        [name] NVARCHAR(150) NOT NULL,
        [address] NVARCHAR(255) NULL,
        [ward] NVARCHAR(120) NULL,
        [surface] NVARCHAR(60) NULL,
        [open_hours] NVARCHAR(MAX) NULL,
        [is_active] BIT NOT NULL DEFAULT 1,
        CHECK ([open_hours] IS NULL OR ISJSON([open_hours], VALUE)=1)
    );
END;
GO

IF DB_NAME() <> N'QL_GIAIBONGDA_KHANHHOA'
    THROW 50000, N'Select QL_GIAIBONGDA_KHANHHOA first.', 1;
IF OBJECT_ID(N'dbo.[users]',N'U') IS NULL
BEGIN
    CREATE TABLE dbo.[users] (
        [user_id] BIGINT IDENTITY(1,1) PRIMARY KEY,
        [username] NVARCHAR(60) NOT NULL UNIQUE,
        [email] NVARCHAR(190) NOT NULL UNIQUE,
        [password_hash] NVARCHAR(255) NOT NULL,
        [full_name] NVARCHAR(150) NULL,
        [phone] NVARCHAR(20) NULL,
        [is_active] BIT NOT NULL DEFAULT 1,
        [created_at] DATETIME2(0) NOT NULL DEFAULT CURRENT_TIMESTAMP
    );
END;
GO

IF DB_NAME() <> N'QL_GIAIBONGDA_KHANHHOA'
    THROW 50000, N'Select QL_GIAIBONGDA_KHANHHOA first.', 1;
IF OBJECT_ID(N'dbo.[user_roles]',N'U') IS NULL
BEGIN
    CREATE TABLE dbo.[user_roles] (
        [user_role_id] BIGINT IDENTITY(1,1) PRIMARY KEY,
        [user_id] BIGINT NOT NULL,
        [competition_id] BIGINT NULL,
        [season_id] BIGINT NULL,
        [role] NVARCHAR(30) NOT NULL,
        [assigned_at] DATETIME2(0) NOT NULL DEFAULT CURRENT_TIMESTAMP,
        [scope_competition] AS ISNULL([competition_id],CONVERT(BIGINT,0)) PERSISTED,
        [scope_season] AS ISNULL([season_id],CONVERT(BIGINT,0)) PERSISTED,
        CONSTRAINT uq_user_role_scope UNIQUE (user_id,scope_competition,scope_season,role),
        FOREIGN KEY(user_id) REFERENCES dbo.[users](user_id),
        FOREIGN KEY(competition_id) REFERENCES dbo.[competitions](competition_id),
        FOREIGN KEY(season_id,competition_id) REFERENCES dbo.[seasons](season_id,competition_id),
        CHECK(role IN ('super_admin','admin','secretary','referee','coach')),
        CHECK((role='super_admin' AND competition_id IS NULL AND season_id IS NULL) OR (role<>'super_admin' AND competition_id IS NOT NULL))
    );
END;
GO

IF DB_NAME() <> N'QL_GIAIBONGDA_KHANHHOA'
    THROW 50000, N'Select QL_GIAIBONGDA_KHANHHOA first.', 1;
IF OBJECT_ID(N'dbo.[groups]',N'U') IS NULL
BEGIN
    CREATE TABLE dbo.[groups] (
        [group_id] BIGINT IDENTITY(1,1) PRIMARY KEY,
        [season_id] BIGINT NOT NULL,
        [code] NVARCHAR(10) NOT NULL,
        [name] NVARCHAR(80) NULL,
        [sort_order] INT NOT NULL DEFAULT 0,
        [is_locked] BIT NOT NULL DEFAULT 0,
        CONSTRAINT uq_group_code UNIQUE (season_id,code),
        CONSTRAINT uq_group_season UNIQUE (group_id,season_id),
        FOREIGN KEY(season_id) REFERENCES dbo.[seasons](season_id),
        CHECK ([sort_order] BETWEEN 0 AND 65535)
    );
END;
GO

IF DB_NAME() <> N'QL_GIAIBONGDA_KHANHHOA'
    THROW 50000, N'Select QL_GIAIBONGDA_KHANHHOA first.', 1;
IF OBJECT_ID(N'dbo.[teams]',N'U') IS NULL
BEGIN
    CREATE TABLE dbo.[teams] (
        [team_id] BIGINT IDENTITY(1,1) PRIMARY KEY,
        [season_id] BIGINT NOT NULL,
        [group_id] BIGINT NULL,
        [coach_user_id] BIGINT NULL,
        [name] NVARCHAR(150) NOT NULL,
        [short_name] NVARCHAR(40) NULL,
        [city] NVARCHAR(120) NULL,
        [logo_url] NVARCHAR(500) NULL,
        [home_color] NVARCHAR(50) NULL,
        [away_color] NVARCHAR(50) NULL,
        [coach_name] NVARCHAR(150) NULL,
        [management_json] NVARCHAR(MAX) NULL,
        [status] NVARCHAR(20) NOT NULL DEFAULT 'pending',
        [review_note] NVARCHAR(MAX) NULL,
        CONSTRAINT uq_team_name UNIQUE (season_id,name),
        CONSTRAINT uq_team_season UNIQUE (team_id,season_id),
        FOREIGN KEY(season_id) REFERENCES dbo.[seasons](season_id),
        FOREIGN KEY(group_id,season_id) REFERENCES dbo.[groups](group_id,season_id),
        FOREIGN KEY(coach_user_id) REFERENCES dbo.[users](user_id),
        CHECK(status IN ('pending','approved','rejected')),
        CHECK ([management_json] IS NULL OR ISJSON([management_json], VALUE)=1)
    );
END;
GO

IF DB_NAME() <> N'QL_GIAIBONGDA_KHANHHOA'
    THROW 50000, N'Select QL_GIAIBONGDA_KHANHHOA first.', 1;
IF OBJECT_ID(N'dbo.[players]',N'U') IS NULL
BEGIN
    CREATE TABLE dbo.[players] (
        [player_id] BIGINT IDENTITY(1,1) PRIMARY KEY,
        [team_id] BIGINT NOT NULL,
        [full_name] NVARCHAR(150) NOT NULL,
        [birth_date] DATE NULL,
        [position] NVARCHAR(8) NULL,
        [jersey_number] TINYINT NULL,
        [eligible] BIT NOT NULL DEFAULT 0,
        [photo_url] NVARCHAR(500) NULL,
        CONSTRAINT uq_player_team UNIQUE (player_id,team_id),
        FOREIGN KEY(team_id) REFERENCES dbo.[teams](team_id),
        CHECK(jersey_number IS NULL OR jersey_number BETWEEN 1 AND 99),
        CHECK(position IS NULL OR position IN ('GK','DF','MF','FW'))
    );
END;
GO

IF DB_NAME() <> N'QL_GIAIBONGDA_KHANHHOA'
    THROW 50000, N'Select QL_GIAIBONGDA_KHANHHOA first.', 1;
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID(N'dbo.[players]') AND name=N'uq_jersey')
    CREATE UNIQUE INDEX [uq_jersey] ON dbo.[players](team_id,jersey_number) WHERE jersey_number IS NOT NULL;
GO

IF DB_NAME() <> N'QL_GIAIBONGDA_KHANHHOA'
    THROW 50000, N'Select QL_GIAIBONGDA_KHANHHOA first.', 1;
IF OBJECT_ID(N'dbo.[player_documents]',N'U') IS NULL
BEGIN
    CREATE TABLE dbo.[player_documents] (
        [document_id] BIGINT IDENTITY(1,1) PRIMARY KEY,
        [player_id] BIGINT NOT NULL,
        [doc_type] NVARCHAR(30) NOT NULL,
        [private_file_key] NVARCHAR(500) NOT NULL,
        [verify_status] NVARCHAR(20) NOT NULL DEFAULT 'pending',
        [verified_by] BIGINT NULL,
        [verified_at] DATETIME2(0) NULL,
        FOREIGN KEY(player_id) REFERENCES dbo.[players](player_id),
        FOREIGN KEY(verified_by) REFERENCES dbo.[users](user_id),
        CHECK(doc_type IN ('identity','medical','insurance')),
        CHECK(verify_status IN ('pending','approved','rejected'))
    );
END;
GO

IF DB_NAME() <> N'QL_GIAIBONGDA_KHANHHOA'
    THROW 50000, N'Select QL_GIAIBONGDA_KHANHHOA first.', 1;
IF OBJECT_ID(N'dbo.[matches]',N'U') IS NULL
BEGIN
    CREATE TABLE dbo.[matches] (
        [match_id] BIGINT IDENTITY(1,1) PRIMARY KEY,
        [season_id] BIGINT NOT NULL,
        [group_id] BIGINT NULL,
        [venue_id] BIGINT NULL,
        [home_team_id] BIGINT NULL,
        [away_team_id] BIGINT NULL,
        [round_number] INT NULL,
        [stage] NVARCHAR(30) NOT NULL DEFAULT 'group',
        [scheduled_at] DATETIME2(0) NULL,
        [status] NVARCHAR(20) NOT NULL DEFAULT 'upcoming',
        [match_phase] NVARCHAR(20) NULL,
        [home_score] INT NULL,
        [away_score] INT NULL,
        [penalty_home] TINYINT NULL,
        [penalty_away] TINYINT NULL,
        [result_type] NVARCHAR(20) NOT NULL DEFAULT 'normal',
        [winner_team_id] BIGINT NULL,
        [next_match_id] BIGINT NULL,
        [next_slot] NVARCHAR(4) NULL,
        CONSTRAINT uq_match_season UNIQUE (match_id,season_id),
        FOREIGN KEY(season_id) REFERENCES dbo.[seasons](season_id),
        FOREIGN KEY(group_id,season_id) REFERENCES dbo.[groups](group_id,season_id),
        FOREIGN KEY(venue_id) REFERENCES dbo.[venues](venue_id),
        FOREIGN KEY(home_team_id,season_id) REFERENCES dbo.[teams](team_id,season_id),
        FOREIGN KEY(away_team_id,season_id) REFERENCES dbo.[teams](team_id,season_id),
        FOREIGN KEY(winner_team_id,season_id) REFERENCES dbo.[teams](team_id,season_id),
        FOREIGN KEY(next_match_id,season_id) REFERENCES dbo.[matches](match_id,season_id),
        CHECK(home_team_id IS NULL OR away_team_id IS NULL OR home_team_id<>away_team_id),
        CHECK(stage IN ('group','roundrobin','quarterfinal','semifinal','final')),
        CHECK(status IN ('upcoming','live','finished','cancelled')),
        CHECK(result_type IN ('normal','penalty','forfeit')),
        CHECK(status<>'finished' OR (home_team_id IS NOT NULL AND away_team_id IS NOT NULL AND home_score IS NOT NULL AND away_score IS NOT NULL)),
        CHECK(next_slot IS NULL OR next_slot IN ('home','away')),
        CHECK ([round_number] BETWEEN 0 AND 65535),
        CHECK ([home_score] BETWEEN 0 AND 65535),
        CHECK ([away_score] BETWEEN 0 AND 65535)
    );
END;
GO

IF DB_NAME() <> N'QL_GIAIBONGDA_KHANHHOA'
    THROW 50000, N'Select QL_GIAIBONGDA_KHANHHOA first.', 1;
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID(N'dbo.[matches]') AND name=N'ix_match_schedule')
    CREATE INDEX [ix_match_schedule] ON dbo.[matches](season_id,scheduled_at);
GO

IF DB_NAME() <> N'QL_GIAIBONGDA_KHANHHOA'
    THROW 50000, N'Select QL_GIAIBONGDA_KHANHHOA first.', 1;
IF OBJECT_ID(N'dbo.[match_lineups]',N'U') IS NULL
BEGIN
    CREATE TABLE dbo.[match_lineups] (
        [lineup_id] BIGINT IDENTITY(1,1) PRIMARY KEY,
        [match_id] BIGINT NOT NULL,
        [team_id] BIGINT NOT NULL,
        [player_id] BIGINT NOT NULL,
        [selection_type] NVARCHAR(20) NOT NULL,
        [is_captain] BIT NOT NULL DEFAULT 0,
        [match_status] NVARCHAR(20) NOT NULL DEFAULT 'bench',
        [approved_by] BIGINT NULL,
        [approved_at] DATETIME2(0) NULL,
        CONSTRAINT uq_lineup_player UNIQUE (match_id,player_id),
        FOREIGN KEY(match_id) REFERENCES dbo.[matches](match_id),
        FOREIGN KEY(team_id) REFERENCES dbo.[teams](team_id),
        FOREIGN KEY(player_id,team_id) REFERENCES dbo.[players](player_id,team_id),
        FOREIGN KEY(approved_by) REFERENCES dbo.[users](user_id),
        CHECK(selection_type IN ('starter','substitute')),
        CHECK(match_status IN ('on_field','bench','off_field','sent_off'))
    );
END;
GO

IF DB_NAME() <> N'QL_GIAIBONGDA_KHANHHOA'
    THROW 50000, N'Select QL_GIAIBONGDA_KHANHHOA first.', 1;
IF OBJECT_ID(N'dbo.[match_officials]',N'U') IS NULL
BEGIN
    CREATE TABLE dbo.[match_officials] (
        [official_id] BIGINT IDENTITY(1,1) PRIMARY KEY,
        [match_id] BIGINT NOT NULL,
        [user_id] BIGINT NOT NULL,
        [official_role] NVARCHAR(30) NOT NULL,
        [assigned_by] BIGINT NULL,
        [status] NVARCHAR(20) NOT NULL DEFAULT 'assigned',
        CONSTRAINT uq_official UNIQUE (match_id,user_id,official_role),
        FOREIGN KEY(match_id) REFERENCES dbo.[matches](match_id),
        FOREIGN KEY(user_id) REFERENCES dbo.[users](user_id),
        FOREIGN KEY(assigned_by) REFERENCES dbo.[users](user_id),
        CHECK(official_role IN ('referee','assistant','supervisor')),
        CHECK(status IN ('assigned','confirmed','cancelled'))
    );
END;
GO

IF DB_NAME() <> N'QL_GIAIBONGDA_KHANHHOA'
    THROW 50000, N'Select QL_GIAIBONGDA_KHANHHOA first.', 1;
IF OBJECT_ID(N'dbo.[match_events]',N'U') IS NULL
BEGIN
    CREATE TABLE dbo.[match_events] (
        [event_id] BIGINT IDENTITY(1,1) PRIMARY KEY,
        [match_id] BIGINT NOT NULL,
        [team_id] BIGINT NOT NULL,
        [player_id] BIGINT NULL,
        [assist_player_id] BIGINT NULL,
        [related_player_id] BIGINT NULL,
        [minute] INT NOT NULL DEFAULT 0,
        [event_type] NVARCHAR(20) NOT NULL,
        [recorded_by] BIGINT NULL,
        [is_valid] BIT NOT NULL DEFAULT 1,
        FOREIGN KEY(match_id) REFERENCES dbo.[matches](match_id),
        FOREIGN KEY(team_id) REFERENCES dbo.[teams](team_id),
        FOREIGN KEY(player_id) REFERENCES dbo.[players](player_id),
        FOREIGN KEY(assist_player_id) REFERENCES dbo.[players](player_id),
        FOREIGN KEY(related_player_id) REFERENCES dbo.[players](player_id),
        FOREIGN KEY(recorded_by) REFERENCES dbo.[users](user_id),
        CHECK(event_type IN ('goal','own_goal','yellow','red','substitution')),
        CHECK ([minute] BETWEEN 0 AND 65535)
    );
END;
GO

IF DB_NAME() <> N'QL_GIAIBONGDA_KHANHHOA'
    THROW 50000, N'Select QL_GIAIBONGDA_KHANHHOA first.', 1;
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID(N'dbo.[match_events]') AND name=N'ix_event_match')
    CREATE INDEX [ix_event_match] ON dbo.[match_events](match_id,minute);
GO

IF DB_NAME() <> N'QL_GIAIBONGDA_KHANHHOA'
    THROW 50000, N'Select QL_GIAIBONGDA_KHANHHOA first.', 1;
IF OBJECT_ID(N'dbo.[match_reports]',N'U') IS NULL
BEGIN
    CREATE TABLE dbo.[match_reports] (
        [report_id] BIGINT IDENTITY(1,1) PRIMARY KEY,
        [match_id] BIGINT NOT NULL UNIQUE,
        [submitted_by] BIGINT NULL,
        [summary] NVARCHAR(MAX) NULL,
        [submitted_at] DATETIME2(0) NULL,
        [approved_by] BIGINT NULL,
        [approved_at] DATETIME2(0) NULL,
        [is_locked] BIT NOT NULL DEFAULT 0,
        FOREIGN KEY(match_id) REFERENCES dbo.[matches](match_id),
        FOREIGN KEY(submitted_by) REFERENCES dbo.[users](user_id),
        FOREIGN KEY(approved_by) REFERENCES dbo.[users](user_id)
    );
END;
GO

IF DB_NAME() <> N'QL_GIAIBONGDA_KHANHHOA'
    THROW 50000, N'Select QL_GIAIBONGDA_KHANHHOA first.', 1;
IF OBJECT_ID(N'dbo.[disciplinary_cases]',N'U') IS NULL
BEGIN
    CREATE TABLE dbo.[disciplinary_cases] (
        [case_id] BIGINT IDENTITY(1,1) PRIMARY KEY,
        [season_id] BIGINT NOT NULL,
        [match_id] BIGINT NULL,
        [team_id] BIGINT NULL,
        [player_id] BIGINT NULL,
        [violation] NVARCHAR(MAX) NOT NULL,
        [ban_matches] TINYINT NOT NULL DEFAULT 0,
        [served_matches] TINYINT NOT NULL DEFAULT 0,
        [effective_from] DATETIME2(0) NULL,
        [fine_amount] DECIMAL(12,2) NOT NULL DEFAULT 0,
        [status] NVARCHAR(20) NOT NULL DEFAULT 'open',
        [decided_by] BIGINT NULL,
        [decided_at] DATETIME2(0) NULL,
        FOREIGN KEY(season_id) REFERENCES dbo.[seasons](season_id),
        FOREIGN KEY(match_id,season_id) REFERENCES dbo.[matches](match_id,season_id),
        FOREIGN KEY(team_id,season_id) REFERENCES dbo.[teams](team_id,season_id),
        FOREIGN KEY(player_id) REFERENCES dbo.[players](player_id),
        FOREIGN KEY(decided_by) REFERENCES dbo.[users](user_id),
        CHECK(served_matches<=ban_matches),
        CHECK(fine_amount>=0),
        CHECK(status IN ('open','decided','closed'))
    );
END;
GO

IF DB_NAME() <> N'QL_GIAIBONGDA_KHANHHOA'
    THROW 50000, N'Select QL_GIAIBONGDA_KHANHHOA first.', 1;
IF OBJECT_ID(N'dbo.[appeals]',N'U') IS NULL
BEGIN
    CREATE TABLE dbo.[appeals] (
        [appeal_id] BIGINT IDENTITY(1,1) PRIMARY KEY,
        [match_id] BIGINT NOT NULL,
        [team_id] BIGINT NOT NULL,
        [submitted_by] BIGINT NOT NULL,
        [case_id] BIGINT NULL,
        [content] NVARCHAR(MAX) NOT NULL,
        [status] NVARCHAR(20) NOT NULL DEFAULT 'pending',
        [decision_text] NVARCHAR(MAX) NULL,
        [reviewed_by] BIGINT NULL,
        [created_at] DATETIME2(0) NOT NULL DEFAULT CURRENT_TIMESTAMP,
        FOREIGN KEY(match_id) REFERENCES dbo.[matches](match_id),
        FOREIGN KEY(team_id) REFERENCES dbo.[teams](team_id),
        FOREIGN KEY(submitted_by) REFERENCES dbo.[users](user_id),
        FOREIGN KEY(case_id) REFERENCES dbo.[disciplinary_cases](case_id),
        FOREIGN KEY(reviewed_by) REFERENCES dbo.[users](user_id),
        CHECK(status IN ('pending','approved','rejected'))
    );
END;
GO

IF DB_NAME() <> N'QL_GIAIBONGDA_KHANHHOA'
    THROW 50000, N'Select QL_GIAIBONGDA_KHANHHOA first.', 1;
IF OBJECT_ID(N'dbo.[team_finances]',N'U') IS NULL
BEGIN
    CREATE TABLE dbo.[team_finances] (
        [finance_id] BIGINT IDENTITY(1,1) PRIMARY KEY,
        [team_id] BIGINT NOT NULL,
        [case_id] BIGINT NULL,
        [transaction_type] NVARCHAR(20) NOT NULL,
        [amount] DECIMAL(12,2) NOT NULL,
        [occurred_at] DATETIME2(0) NOT NULL DEFAULT CURRENT_TIMESTAMP,
        [note] NVARCHAR(MAX) NULL,
        FOREIGN KEY(team_id) REFERENCES dbo.[teams](team_id),
        FOREIGN KEY(case_id) REFERENCES dbo.[disciplinary_cases](case_id),
        CHECK(amount>0),
        CHECK(transaction_type IN ('deposit','fine','refund'))
    );
END;
GO

IF DB_NAME() <> N'QL_GIAIBONGDA_KHANHHOA'
    THROW 50000, N'Select QL_GIAIBONGDA_KHANHHOA first.', 1;
IF OBJECT_ID(N'dbo.[news]',N'U') IS NULL
BEGIN
    CREATE TABLE dbo.[news] (
        [news_id] BIGINT IDENTITY(1,1) PRIMARY KEY,
        [season_id] BIGINT NULL,
        [author_id] BIGINT NULL,
        [title] NVARCHAR(255) NOT NULL,
        [slug] NVARCHAR(255) NOT NULL UNIQUE,
        [category] NVARCHAR(30) NOT NULL DEFAULT 'news',
        [content] NVARCHAR(MAX) NOT NULL,
        [image_url] NVARCHAR(500) NULL,
        [status] NVARCHAR(20) NOT NULL DEFAULT 'draft',
        [published_at] DATETIME2(0) NULL,
        [updated_at] DATETIME2(0) NULL,
        FOREIGN KEY(season_id) REFERENCES dbo.[seasons](season_id),
        FOREIGN KEY(author_id) REFERENCES dbo.[users](user_id),
        CHECK(category IN ('news','announcement')),
        CHECK(status IN ('draft','published','hidden'))
    );
END;
GO

IF DB_NAME() <> N'QL_GIAIBONGDA_KHANHHOA'
    THROW 50000, N'Select QL_GIAIBONGDA_KHANHHOA first.', 1;
IF OBJECT_ID(N'dbo.[regulations]',N'U') IS NULL
BEGIN
    CREATE TABLE dbo.[regulations] (
        [regulation_id] BIGINT IDENTITY(1,1) PRIMARY KEY,
        [season_id] BIGINT NOT NULL,
        [title] NVARCHAR(255) NOT NULL,
        [content] NVARCHAR(MAX) NULL,
        [attachment_url] NVARCHAR(500) NULL,
        [version] INT NOT NULL DEFAULT 1,
        [effective_at] DATE NULL,
        [status] NVARCHAR(20) NOT NULL DEFAULT 'draft',
        [updated_by] BIGINT NULL,
        CONSTRAINT uq_regulation_version UNIQUE (season_id,title,version),
        FOREIGN KEY(season_id) REFERENCES dbo.[seasons](season_id),
        FOREIGN KEY(updated_by) REFERENCES dbo.[users](user_id),
        CHECK(status IN ('draft','published','hidden')),
        CHECK ([version] BETWEEN 0 AND 65535)
    );
END;
GO

IF DB_NAME() <> N'QL_GIAIBONGDA_KHANHHOA'
    THROW 50000, N'Select QL_GIAIBONGDA_KHANHHOA first.', 1;
IF OBJECT_ID(N'dbo.[audit_logs]',N'U') IS NULL
BEGIN
    CREATE TABLE dbo.[audit_logs] (
        [log_id] BIGINT IDENTITY(1,1) PRIMARY KEY,
        [actor_user_id] BIGINT NULL,
        [action] NVARCHAR(100) NOT NULL,
        [entity_name] NVARCHAR(100) NOT NULL,
        [entity_id] BIGINT NULL,
        [old_data] NVARCHAR(MAX) NULL,
        [new_data] NVARCHAR(MAX) NULL,
        [created_at] DATETIME2(0) NOT NULL DEFAULT CURRENT_TIMESTAMP,
        [ip_address] NVARCHAR(45) NULL,
        FOREIGN KEY(actor_user_id) REFERENCES dbo.[users](user_id),
        CHECK ([old_data] IS NULL OR ISJSON([old_data], VALUE)=1),
        CHECK ([new_data] IS NULL OR ISJSON([new_data], VALUE)=1)
    );
END;
GO

IF DB_NAME() <> N'QL_GIAIBONGDA_KHANHHOA'
    THROW 50000, N'Select QL_GIAIBONGDA_KHANHHOA first.', 1;
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID(N'dbo.[audit_logs]') AND name=N'ix_audit_entity')
    CREATE INDEX [ix_audit_entity] ON dbo.[audit_logs](entity_name,entity_id,created_at);
GO

IF DB_NAME() <> N'QL_GIAIBONGDA_KHANHHOA'
    THROW 50000, N'Select QL_GIAIBONGDA_KHANHHOA first.', 1;
IF OBJECT_ID(N'dbo.[import_jobs]',N'U') IS NULL
BEGIN
    CREATE TABLE dbo.[import_jobs] (
        [job_id] BIGINT IDENTITY(1,1) PRIMARY KEY,
        [user_id] BIGINT NOT NULL,
        [season_id] BIGINT NULL,
        [job_type] NVARCHAR(30) NOT NULL,
        [file_name] NVARCHAR(255) NULL,
        [status] NVARCHAR(20) NOT NULL DEFAULT 'pending',
        [total_rows] BIGINT NOT NULL DEFAULT 0,
        [success_rows] BIGINT NOT NULL DEFAULT 0,
        [error_rows] BIGINT NOT NULL DEFAULT 0,
        [error_details] NVARCHAR(MAX) NULL,
        [created_at] DATETIME2(0) NOT NULL DEFAULT CURRENT_TIMESTAMP,
        FOREIGN KEY(user_id) REFERENCES dbo.[users](user_id),
        FOREIGN KEY(season_id) REFERENCES dbo.[seasons](season_id),
        CHECK(status IN ('pending','completed','failed')),
        CHECK(success_rows+error_rows<=total_rows),
        CHECK ([total_rows] BETWEEN 0 AND 4294967295),
        CHECK ([success_rows] BETWEEN 0 AND 4294967295),
        CHECK ([error_rows] BETWEEN 0 AND 4294967295),
        CHECK ([error_details] IS NULL OR ISJSON([error_details], VALUE)=1)
    );
END;
GO

