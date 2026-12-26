@echo off
setlocal
cd /d "%~dp0"
set "BIN="
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\javac.exe" set "BIN=%JAVA_HOME%\bin\"
if not defined BIN for /d %%D in ("%USERPROFILE%\.jdks\*") do if exist "%%~fD\bin\javac.exe" set "BIN=%%~fD\bin\"
if exist "SmartTailor.jar" (
  "%BIN%java.exe" -jar SmartTailor.jar
) else (
  "%BIN%javac.exe" --release 17 -encoding UTF-8 -d out src\tailor\*.java
  if errorlevel 1 goto failed
  "%BIN%java.exe" -cp out tailor.SmartTailor
)
if not errorlevel 1 exit /b 0
:failed
echo Smart Tailor requires Java 17 or later. Check your JDK and the message above.
pause
exit /b 1
