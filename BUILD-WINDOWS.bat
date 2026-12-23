@echo off
setlocal
cd /d "%~dp0"
where java >nul 2>nul || goto missing
where javac >nul 2>nul || goto missing
if not exist build-tools\Launcher.java goto incomplete
java build-tools\Launcher.java %1
if errorlevel 1 goto failed
pause
exit /b 0
:missing
echo Install JDK 25 and make java and javac available on PATH.
goto failed
:incomplete
echo Extract the entire ZIP before starting this file.
:failed
echo No verified new JAR exported. Check START-HERE.html and any build log above.
pause
exit /b 1
