@echo off
setlocal
cd /d "%~dp0"
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\java.exe" set "PATH=%JAVA_HOME%\bin;%PATH%"
where java >nul 2>nul || goto missing
where javac >nul 2>nul || goto missing
if not exist build-tools\Launcher.java goto incomplete
java build-tools\Launcher.java %1
if errorlevel 1 goto failed
pause
exit /b 0
:missing
echo Install the required JDK and make java and javac available on PATH.
goto failed
:incomplete
echo Extract the entire ZIP before starting this file.
:failed
echo BUILD FAILED. No verified new JAR exported. Check START-HERE.html and any build log above.
pause
exit /b 1
