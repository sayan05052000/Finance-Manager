param(
    [ValidateSet("app-image", "msi", "exe")]
    [string]$PackageType = "app-image"
)
$ErrorActionPreference = "Stop"
$RepoRoot = Split-Path -Parent $PSScriptRoot
$BuildRoot = if ($PSScriptRoot -like "*OneDrive*") { "C:\build\FinanceManagerWindows" } else { $PSScriptRoot }
$WinBuildDir = if ($PSScriptRoot -like "*OneDrive*") { Join-Path $BuildRoot "root" } else { Join-Path $PSScriptRoot "build" }
$DistDir = Join-Path $WinBuildDir "install\FinanceManagerWindows\lib"
$JPackageOut = Join-Path $WinBuildDir "jpackage"
$InstallDir = Join-Path $env:LOCALAPPDATA "Programs\FinanceManagerApp"
$Version = "7.5"

Write-Host "Running Windows checks and installDist..." -ForegroundColor Cyan
$GradleArgs = @("-p", $PSScriptRoot, "check", "installDist", "--no-daemon")
if ($PSScriptRoot -like "*OneDrive*") {
    $GradleArgs += "-Pproject.buildDir=$BuildRoot"
}
& (Join-Path $RepoRoot "finance-android\gradlew.bat") @GradleArgs
if ($LASTEXITCODE -ne 0) { throw "Gradle build failed." }

$running = Get-Process -Name "Finance Manager" -ErrorAction SilentlyContinue
if ($running) {
    Write-Host "Stopping running Finance Manager process before updating binaries..." -ForegroundColor Yellow
    $running | Stop-Process -Force
    Start-Sleep -Milliseconds 600
}

$AppImage = Join-Path $JPackageOut "Finance Manager"
if (Test-Path $AppImage) { Remove-Item $AppImage -Recurse -Force }

Write-Host "Packaging Windows $PackageType v$Version via jpackage..." -ForegroundColor Cyan
jpackage `
    --type $PackageType `
    --name "Finance Manager" `
    --app-version $Version `
    --input $DistDir `
    --main-jar FinanceManagerWindows.jar `
    --main-class com.samiy.financemanager.desktop.MainKt `
    --icon (Join-Path $PSScriptRoot "src\main\resources\finmngr.ico") `
    --dest $JPackageOut
if ($LASTEXITCODE -ne 0) { throw "jpackage failed." }

if ($PackageType -eq "app-image") {
    New-Item -ItemType Directory -Force -Path $InstallDir | Out-Null
    Copy-Item (Join-Path $AppImage "*") -Destination $InstallDir -Recurse -Force
} else {
    Write-Host "Created Windows $PackageType installer in $JPackageOut" -ForegroundColor Green
}

# Refresh Start Menu shortcut and Windows Explorer icon cache so taskbar updates immediately
$startShortcut = Join-Path $env:APPDATA "Microsoft\Windows\Start Menu\Programs\Finance Manager.lnk"
if (Test-Path $startShortcut) {
    $ws = New-Object -ComObject WScript.Shell
    $sc = $ws.CreateShortcut($startShortcut)
    $sc.IconLocation = (Join-Path $InstallDir "Finance Manager.exe") + ",0"
    $sc.Save()
    (Get-Item $startShortcut).LastWriteTime = Get-Date
}
$ie4 = Join-Path $env:SystemRoot "System32\ie4uinit.exe"
if (Test-Path $ie4) { & $ie4 -show | Out-Null }

Write-Host "Installed Finance Manager v$Version to $InstallDir" -ForegroundColor Green
