@echo off
rem Original Materie/AI-assisted work, 2026-12-06. MIT; see LICENSE.
setlocal DisableDelayedExpansion
set "MCA_JAVA=java.exe"
if defined JAVA_HOME set "MCA_JAVA=%JAVA_HOME%\bin\java.exe"
"%MCA_JAVA%" -cp "%~dp0updater.jar" dev.materie.monocreate.setup.ServerEntry %*
set "MCA_RESULT=%ERRORLEVEL%"
if not "%MCA_RESULT%"=="0" echo Server operation cancelled or failed. Preserve logs/backups; do not start or retry blindly.
pause
exit /b %MCA_RESULT%
