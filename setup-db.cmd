@echo off
setlocal
call "%~dp0java-web\setup-db.cmd" %*
exit /b %errorlevel%
