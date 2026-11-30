@echo off
set DIST_BAT=%~dp0finance-windows\build\install\FinanceManagerWindows\bin\FinanceManagerWindows.bat
if exist "%DIST_BAT%" (
    start "" "%DIST_BAT%"
) else (
    cd /d "%~dp0finance-windows"
    ..\finance-android\gradlew.bat -p "%~dp0finance-windows" run
    pause
)
