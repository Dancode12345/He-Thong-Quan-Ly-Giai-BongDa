@echo off
setlocal
call "%~dp0java-web\create-admin.cmd"
exit /b %errorlevel%
