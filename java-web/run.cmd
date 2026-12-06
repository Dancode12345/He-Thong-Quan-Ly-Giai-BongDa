@echo off
setlocal
cd /d "%~dp0"
echo [1/2] Building and testing football.war...
call "%~dp0mvnw.cmd" -B clean verify
if errorlevel 1 exit /b %errorlevel%
echo [2/2] Starting embedded Tomcat (Ctrl+C to stop)...
call "%~dp0mvnw.cmd" -B -f dev-runner/pom.xml compile exec:exec %*
exit /b %errorlevel%
