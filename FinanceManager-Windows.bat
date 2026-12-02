@echo off
set INSTALLED_EXE=%LOCALAPPDATA%\Programs\FinanceManagerApp\Finance Manager.exe
set DIST_BAT=%~dp0finance-windows\build\install\FinanceManagerWindows\bin\FinanceManagerWindows.bat
set EXT_DIST_BAT=C:\build\FinanceManagerWindows\root\install\FinanceManagerWindows\bin\FinanceManagerWindows.bat
if exist "%INSTALLED_EXE%" (
    start "" "%INSTALLED_EXE%"
) else if exist "%EXT_DIST_BAT%" (
    start "" "%EXT_DIST_BAT%"
) else if exist "%DIST_BAT%" (
    start "" "%DIST_BAT%"
) else (
    cd /d "%~dp0finance-windows"
    ..\finance-android\gradlew.bat -p "%~dp0finance-windows" run
    pause
)
