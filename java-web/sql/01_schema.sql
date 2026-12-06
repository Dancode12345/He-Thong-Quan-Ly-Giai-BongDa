-- MySQL 8.4, schema v1. Dev database only. No DROP or DELETE.
CREATE DATABASE IF NOT EXISTS khanh_hoa_football_mvc CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE khanh_hoa_football_mvc;

CREATE TABLE IF NOT EXISTS `competitions` (
  competition_id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(200) NOT NULL, organizer VARCHAR(200) NOT NULL, description TEXT,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uq_competition_name_org(name,organizer)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS `seasons` (
  season_id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  competition_id BIGINT UNSIGNED NOT NULL, name VARCHAR(120) NOT NULL,
  start_date DATE NOT NULL, end_date DATE NULL, format VARCHAR(20) NOT NULL DEFAULT 'roundrobin',
  players_per_side TINYINT UNSIGNED NOT NULL DEFAULT 11, points_win TINYINT UNSIGNED NOT NULL DEFAULT 3,
  points_draw TINYINT UNSIGNED NOT NULL DEFAULT 1, points_loss TINYINT UNSIGNED NOT NULL DEFAULT 0,
  tiebreak_rules JSON NULL, status VARCHAR(20) NOT NULL DEFAULT 'draft',
  registration_closed BOOLEAN NOT NULL DEFAULT FALSE,
  UNIQUE KEY uq_season_name(competition_id,name), UNIQUE KEY uq_season_comp(season_id,competition_id),
  FOREIGN KEY(competition_id) REFERENCES competitions(competition_id),
  CHECK(end_date IS NULL OR end_date >= start_date), CHECK(format IN ('roundrobin','groups')),
  CHECK(players_per_side BETWEEN 1 AND 11), CHECK(status IN ('draft','scheduled','ongoing','finished','cancelled'))
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS `venues` (
  venue_id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY, name VARCHAR(150) NOT NULL,
  address VARCHAR(255), ward VARCHAR(120), surface VARCHAR(60), open_hours JSON,
  is_active BOOLEAN NOT NULL DEFAULT TRUE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS `users` (
  user_id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY, username VARCHAR(60) NOT NULL UNIQUE,
  email VARCHAR(190) NOT NULL UNIQUE, password_hash VARCHAR(255) NOT NULL, full_name VARCHAR(150),
  phone VARCHAR(20), is_active BOOLEAN NOT NULL DEFAULT TRUE, created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS `user_roles` (
  user_role_id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY, user_id BIGINT UNSIGNED NOT NULL,
  competition_id BIGINT UNSIGNED NULL, season_id BIGINT UNSIGNED NULL, role VARCHAR(30) NOT NULL,
  assigned_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  scope_competition BIGINT UNSIGNED GENERATED ALWAYS AS (COALESCE(competition_id,0)) STORED,
  scope_season BIGINT UNSIGNED GENERATED ALWAYS AS (COALESCE(season_id,0)) STORED,
  UNIQUE KEY uq_user_role_scope(user_id,scope_competition,scope_season,role),
  FOREIGN KEY(user_id) REFERENCES users(user_id), FOREIGN KEY(competition_id) REFERENCES competitions(competition_id),
  FOREIGN KEY(season_id,competition_id) REFERENCES seasons(season_id,competition_id),
  CHECK(role IN ('super_admin','admin','secretary','referee','coach')),
  CHECK((role='super_admin' AND competition_id IS NULL AND season_id IS NULL) OR (role<>'super_admin' AND competition_id IS NOT NULL))
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS `groups` (
  group_id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY, season_id BIGINT UNSIGNED NOT NULL,
  code VARCHAR(10) NOT NULL, name VARCHAR(80), sort_order SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  is_locked BOOLEAN NOT NULL DEFAULT FALSE, UNIQUE KEY uq_group_code(season_id,code),
  UNIQUE KEY uq_group_season(group_id,season_id),
  FOREIGN KEY(season_id) REFERENCES seasons(season_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS `teams` (
  team_id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY, season_id BIGINT UNSIGNED NOT NULL,
  group_id BIGINT UNSIGNED NULL, coach_user_id BIGINT UNSIGNED NULL, name VARCHAR(150) NOT NULL,
  short_name VARCHAR(40), city VARCHAR(120), logo_url VARCHAR(500), home_color VARCHAR(50), away_color VARCHAR(50),
  coach_name VARCHAR(150), management_json JSON, status VARCHAR(20) NOT NULL DEFAULT 'pending', review_note TEXT,
  UNIQUE KEY uq_team_name(season_id,name), UNIQUE KEY uq_team_season(team_id,season_id),
  FOREIGN KEY(season_id) REFERENCES seasons(season_id), FOREIGN KEY(group_id,season_id) REFERENCES `groups`(group_id,season_id),
  FOREIGN KEY(coach_user_id) REFERENCES users(user_id), CHECK(status IN ('pending','approved','rejected'))
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS `players` (
  player_id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY, team_id BIGINT UNSIGNED NOT NULL,
  full_name VARCHAR(150) NOT NULL, birth_date DATE, position VARCHAR(8), jersey_number TINYINT UNSIGNED,
  eligible BOOLEAN NOT NULL DEFAULT FALSE, photo_url VARCHAR(500),
  UNIQUE KEY uq_jersey(team_id,jersey_number), UNIQUE KEY uq_player_team(player_id,team_id),
  FOREIGN KEY(team_id) REFERENCES teams(team_id), CHECK(jersey_number IS NULL OR jersey_number BETWEEN 1 AND 99),
  CHECK(position IS NULL OR position IN ('GK','DF','MF','FW'))
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS `player_documents` (
  document_id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY, player_id BIGINT UNSIGNED NOT NULL,
  doc_type VARCHAR(30) NOT NULL, private_file_key VARCHAR(500) NOT NULL, verify_status VARCHAR(20) NOT NULL DEFAULT 'pending',
  verified_by BIGINT UNSIGNED, verified_at DATETIME,
  FOREIGN KEY(player_id) REFERENCES players(player_id), FOREIGN KEY(verified_by) REFERENCES users(user_id),
  CHECK(doc_type IN ('identity','medical','insurance')), CHECK(verify_status IN ('pending','approved','rejected'))
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS `matches` (
  match_id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY, season_id BIGINT UNSIGNED NOT NULL,
  group_id BIGINT UNSIGNED, venue_id BIGINT UNSIGNED, home_team_id BIGINT UNSIGNED, away_team_id BIGINT UNSIGNED,
  round_number SMALLINT UNSIGNED, stage VARCHAR(30) NOT NULL DEFAULT 'group', scheduled_at DATETIME,
  status VARCHAR(20) NOT NULL DEFAULT 'upcoming', match_phase VARCHAR(20),
  home_score SMALLINT UNSIGNED, away_score SMALLINT UNSIGNED, penalty_home TINYINT UNSIGNED, penalty_away TINYINT UNSIGNED,
  result_type VARCHAR(20) NOT NULL DEFAULT 'normal', winner_team_id BIGINT UNSIGNED, next_match_id BIGINT UNSIGNED, next_slot VARCHAR(4),
  UNIQUE KEY uq_match_season(match_id,season_id), INDEX ix_match_schedule(season_id,scheduled_at),
  FOREIGN KEY(season_id) REFERENCES seasons(season_id), FOREIGN KEY(group_id,season_id) REFERENCES `groups`(group_id,season_id),
  FOREIGN KEY(venue_id) REFERENCES venues(venue_id), FOREIGN KEY(home_team_id,season_id) REFERENCES teams(team_id,season_id),
  FOREIGN KEY(away_team_id,season_id) REFERENCES teams(team_id,season_id), FOREIGN KEY(winner_team_id,season_id) REFERENCES teams(team_id,season_id),
  FOREIGN KEY(next_match_id,season_id) REFERENCES matches(match_id,season_id),
  CHECK(home_team_id IS NULL OR away_team_id IS NULL OR home_team_id<>away_team_id),
  CHECK(stage IN ('group','roundrobin','quarterfinal','semifinal','final')),
  CHECK(status IN ('upcoming','live','finished','cancelled')),
  CHECK(result_type IN ('normal','penalty','forfeit')),
  CHECK(status<>'finished' OR (home_team_id IS NOT NULL AND away_team_id IS NOT NULL AND home_score IS NOT NULL AND away_score IS NOT NULL)),
  CHECK(next_slot IS NULL OR next_slot IN ('home','away'))
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS `match_lineups` (
  lineup_id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY, match_id BIGINT UNSIGNED NOT NULL,
  team_id BIGINT UNSIGNED NOT NULL, player_id BIGINT UNSIGNED NOT NULL, selection_type VARCHAR(20) NOT NULL,
  is_captain BOOLEAN NOT NULL DEFAULT FALSE, match_status VARCHAR(20) NOT NULL DEFAULT 'bench',
  approved_by BIGINT UNSIGNED, approved_at DATETIME,
  UNIQUE KEY uq_lineup_player(match_id,player_id),
  FOREIGN KEY(match_id) REFERENCES matches(match_id), FOREIGN KEY(team_id) REFERENCES teams(team_id),
  FOREIGN KEY(player_id,team_id) REFERENCES players(player_id,team_id), FOREIGN KEY(approved_by) REFERENCES users(user_id),
  CHECK(selection_type IN ('starter','substitute')), CHECK(match_status IN ('on_field','bench','off_field','sent_off'))
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS `match_officials` (
  official_id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY, match_id BIGINT UNSIGNED NOT NULL,
  user_id BIGINT UNSIGNED NOT NULL, official_role VARCHAR(30) NOT NULL, assigned_by BIGINT UNSIGNED,
  status VARCHAR(20) NOT NULL DEFAULT 'assigned', UNIQUE KEY uq_official(match_id,user_id,official_role),
  FOREIGN KEY(match_id) REFERENCES matches(match_id), FOREIGN KEY(user_id) REFERENCES users(user_id),
  FOREIGN KEY(assigned_by) REFERENCES users(user_id), CHECK(official_role IN ('referee','assistant','supervisor')),
  CHECK(status IN ('assigned','confirmed','cancelled'))
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS `match_events` (
  event_id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY, match_id BIGINT UNSIGNED NOT NULL,
  team_id BIGINT UNSIGNED NOT NULL, player_id BIGINT UNSIGNED, assist_player_id BIGINT UNSIGNED, related_player_id BIGINT UNSIGNED,
  minute SMALLINT UNSIGNED NOT NULL DEFAULT 0, event_type VARCHAR(20) NOT NULL, recorded_by BIGINT UNSIGNED,
  is_valid BOOLEAN NOT NULL DEFAULT TRUE, INDEX ix_event_match(match_id,minute),
  FOREIGN KEY(match_id) REFERENCES matches(match_id), FOREIGN KEY(team_id) REFERENCES teams(team_id),
  FOREIGN KEY(player_id) REFERENCES players(player_id), FOREIGN KEY(assist_player_id) REFERENCES players(player_id),
  FOREIGN KEY(related_player_id) REFERENCES players(player_id), FOREIGN KEY(recorded_by) REFERENCES users(user_id),
  CHECK(event_type IN ('goal','own_goal','yellow','red','substitution'))
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS `match_reports` (
  report_id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY, match_id BIGINT UNSIGNED NOT NULL UNIQUE,
  submitted_by BIGINT UNSIGNED, summary TEXT, submitted_at DATETIME, approved_by BIGINT UNSIGNED, approved_at DATETIME,
  is_locked BOOLEAN NOT NULL DEFAULT FALSE, FOREIGN KEY(match_id) REFERENCES matches(match_id),
  FOREIGN KEY(submitted_by) REFERENCES users(user_id), FOREIGN KEY(approved_by) REFERENCES users(user_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS `disciplinary_cases` (
  case_id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY, season_id BIGINT UNSIGNED NOT NULL,
  match_id BIGINT UNSIGNED, team_id BIGINT UNSIGNED, player_id BIGINT UNSIGNED, violation TEXT NOT NULL,
  ban_matches TINYINT UNSIGNED NOT NULL DEFAULT 0, served_matches TINYINT UNSIGNED NOT NULL DEFAULT 0,
  effective_from DATETIME, fine_amount DECIMAL(12,2) NOT NULL DEFAULT 0, status VARCHAR(20) NOT NULL DEFAULT 'open',
  decided_by BIGINT UNSIGNED, decided_at DATETIME,
  FOREIGN KEY(season_id) REFERENCES seasons(season_id), FOREIGN KEY(match_id,season_id) REFERENCES matches(match_id,season_id),
  FOREIGN KEY(team_id,season_id) REFERENCES teams(team_id,season_id), FOREIGN KEY(player_id) REFERENCES players(player_id),
  FOREIGN KEY(decided_by) REFERENCES users(user_id),
  CHECK(served_matches<=ban_matches), CHECK(fine_amount>=0), CHECK(status IN ('open','decided','closed'))
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS `appeals` (
  appeal_id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY, match_id BIGINT UNSIGNED NOT NULL,
  team_id BIGINT UNSIGNED NOT NULL, submitted_by BIGINT UNSIGNED NOT NULL, case_id BIGINT UNSIGNED,
  content TEXT NOT NULL, status VARCHAR(20) NOT NULL DEFAULT 'pending', decision_text TEXT, reviewed_by BIGINT UNSIGNED,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY(match_id) REFERENCES matches(match_id), FOREIGN KEY(team_id) REFERENCES teams(team_id),
  FOREIGN KEY(submitted_by) REFERENCES users(user_id), FOREIGN KEY(case_id) REFERENCES disciplinary_cases(case_id),
  FOREIGN KEY(reviewed_by) REFERENCES users(user_id), CHECK(status IN ('pending','approved','rejected'))
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS `team_finances` (
  finance_id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY, team_id BIGINT UNSIGNED NOT NULL,
  case_id BIGINT UNSIGNED, transaction_type VARCHAR(20) NOT NULL, amount DECIMAL(12,2) NOT NULL,
  occurred_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, note TEXT,
  FOREIGN KEY(team_id) REFERENCES teams(team_id), FOREIGN KEY(case_id) REFERENCES disciplinary_cases(case_id),
  CHECK(amount>0), CHECK(transaction_type IN ('deposit','fine','refund'))
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS `news` (
  news_id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY, season_id BIGINT UNSIGNED, author_id BIGINT UNSIGNED,
  title VARCHAR(255) NOT NULL, slug VARCHAR(255) NOT NULL UNIQUE, category VARCHAR(30) NOT NULL DEFAULT 'news',
  content LONGTEXT NOT NULL, image_url VARCHAR(500), status VARCHAR(20) NOT NULL DEFAULT 'draft',
  published_at DATETIME, updated_at DATETIME, FOREIGN KEY(season_id) REFERENCES seasons(season_id),
  FOREIGN KEY(author_id) REFERENCES users(user_id), CHECK(category IN ('news','announcement')),
  CHECK(status IN ('draft','published','hidden'))
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS `regulations` (
  regulation_id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY, season_id BIGINT UNSIGNED NOT NULL,
  title VARCHAR(255) NOT NULL, content LONGTEXT, attachment_url VARCHAR(500), version SMALLINT UNSIGNED NOT NULL DEFAULT 1,
  effective_at DATE, status VARCHAR(20) NOT NULL DEFAULT 'draft', updated_by BIGINT UNSIGNED,
  UNIQUE KEY uq_regulation_version(season_id,title,version), FOREIGN KEY(season_id) REFERENCES seasons(season_id),
  FOREIGN KEY(updated_by) REFERENCES users(user_id), CHECK(status IN ('draft','published','hidden'))
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS `audit_logs` (
  log_id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY, actor_user_id BIGINT UNSIGNED,
  action VARCHAR(100) NOT NULL, entity_name VARCHAR(100) NOT NULL, entity_id BIGINT UNSIGNED, old_data JSON, new_data JSON,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, ip_address VARCHAR(45),
  FOREIGN KEY(actor_user_id) REFERENCES users(user_id), INDEX ix_audit_entity(entity_name,entity_id,created_at)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS `import_jobs` (
  job_id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY, user_id BIGINT UNSIGNED NOT NULL,
  season_id BIGINT UNSIGNED, job_type VARCHAR(30) NOT NULL, file_name VARCHAR(255), status VARCHAR(20) NOT NULL DEFAULT 'pending',
  total_rows INT UNSIGNED NOT NULL DEFAULT 0, success_rows INT UNSIGNED NOT NULL DEFAULT 0,
  error_rows INT UNSIGNED NOT NULL DEFAULT 0, error_details JSON, created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY(user_id) REFERENCES users(user_id), FOREIGN KEY(season_id) REFERENCES seasons(season_id),
  CHECK(status IN ('pending','completed','failed')), CHECK(success_rows+error_rows<=total_rows)
) ENGINE=InnoDB;
