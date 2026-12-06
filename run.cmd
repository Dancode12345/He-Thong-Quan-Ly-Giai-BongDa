@echo off
setlocal
call "%~dp0java-web\run.cmd" %*
exit /b %errorlevel%
