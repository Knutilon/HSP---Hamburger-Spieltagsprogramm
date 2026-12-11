@echo off
rem HSP - Hamburger Spieltags-Programm
rem Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
rem
rem SPDX-License-Identifier: AGPL-3.0-or-later
rem Dieses Programm ist freie Software unter der GNU Affero General
rem Public License v3.0; Einzelheiten in der Datei LICENSE.
cd /d "%~dp0"
if not exist "%~dp0Protokoll" mkdir "%~dp0Protokoll" 2>nul
set "HSPOPTS=-XX:ErrorFile=%~dp0Protokoll\hs_err_pid%%p.log"

if exist "jre\bin\javaw.exe" (
  start "" "jre\bin\javaw.exe" "%HSPOPTS%" -jar hsp.jar
  exit /b
)
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\javaw.exe" (
  start "" "%JAVA_HOME%\bin\javaw.exe" "%HSPOPTS%" -jar hsp.jar
  exit /b
)
where javaw >nul 2>nul
if %errorlevel%==0 (
  start "" javaw "%HSPOPTS%" -jar hsp.jar
  exit /b
)
echo.
echo  HSP konnte nicht gestartet werden: Es wurde keine Java-Laufzeit gefunden.
echo.
echo  Der Ordner "jre" muss neben der Datei hsp.jar liegen.
echo  Bitte das ZIP-Archiv vollstaendig entpacken (nicht direkt aus dem ZIP starten).
echo.
pause
