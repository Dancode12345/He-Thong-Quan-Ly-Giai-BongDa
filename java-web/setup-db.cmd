@echo off
setlocal
cd /d "%~dp0"
echo This initializes the EXISTING database selected in config.local.properties or environment.
echo Use a development database only. The SQL Server scripts do not reset tables.
if /i not "%~1"=="--yes" (
  choice /c YN /m "Continue"
  if errorlevel 2 exit /b 1
)
call "%~dp0mvnw.cmd" -B -f dev-runner/pom.xml compile exec:exec -Dfootball.mode=init
exit /b %errorlevel%
