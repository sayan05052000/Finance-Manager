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
$Version = "13.0.0"

Write-Host "Running Windows checks and installDist..." -ForegroundColor Cyan
$InstallOutRoot = Join-Path $WinBuildDir "install"
if ((Test-Path $InstallOutRoot) -and -not (Test-Path (Join-Path $InstallOutRoot "FinanceManagerWindows\bin\FinanceManagerWindows.bat"))) {
    Remove-Item -LiteralPath $InstallOutRoot -Recurse -Force
}
$GradleArgs = @("-p", $PSScriptRoot, "check", "installDist", "--no-daemon")
if ($PSScriptRoot -like "*OneDrive*") {
    $GradleArgs += "-Pproject.buildDir=$BuildRoot"
}
& (Join-Path $RepoRoot "finance-android\gradlew.bat") @GradleArgs
if ($LASTEXITCODE -ne 0) { throw "Gradle build failed." }

$AppName = "FinanceManager"
$AppImage = Join-Path $JPackageOut $AppName
if ($PackageType -eq "app-image") {
    $running = Get-Process -Name $AppName -ErrorAction SilentlyContinue
    if ($running) {
        Write-Host "Stopping running $AppName process before updating binaries..." -ForegroundColor Yellow
        $running | ForEach-Object { Stop-Process -Id $_.Id -Force }
        Start-Sleep -Milliseconds 600
    }

    if (Test-Path $AppImage) { Remove-Item $AppImage -Recurse -Force }
}

# Strip non-Windows-x64 Skiko native libraries from skiko-awt-runtime-all-*.jar (saves ~35 MB on Windows)
Get-ChildItem -LiteralPath $DistDir -Filter "skiko-awt-runtime-all-*.jar" -File | ForEach-Object {
    Add-Type -AssemblyName System.IO.Compression.FileSystem
    $jarPath = $_.FullName
    $tmpPath = "$jarPath.tmp"
    $srcZip = [IO.Compression.ZipFile]::OpenRead($jarPath)
    $dstZip = [IO.Compression.ZipFile]::Open($tmpPath, [IO.Compression.ZipArchiveMode]::Create)
    $kept = 0
    $skipped = 0
    try {
        foreach ($entry in $srcZip.Entries) {
            $name = $entry.FullName
            $keep = ($name -like "META-INF/*") -or ($name -eq "icudtl.dat") -or ($name -like "skiko-windows-x64.*")
            if (-not $keep) {
                $skipped++
                continue
            }
            $dstEntry = $dstZip.CreateEntry($name, [IO.Compression.CompressionLevel]::Optimal)
            $inStream = $entry.Open()
            $outStream = $dstEntry.Open()
            try { $inStream.CopyTo($outStream) } finally {
                $inStream.Dispose()
                $outStream.Dispose()
            }
            $kept++
        }
    } finally {
        $srcZip.Dispose()
        $dstZip.Dispose()
    }
    $oldBytes = (Get-Item $jarPath).Length
    Move-Item -Force $tmpPath $jarPath
    $newBytes = (Get-Item $jarPath).Length
    Write-Host "Stripped $(Split-Path -Leaf $jarPath): kept=$kept skipped=$skipped ($([math]::Round($oldBytes/1MB,2)) MB -> $([math]::Round($newBytes/1MB,2)) MB)" -ForegroundColor Cyan
}

Write-Host "Packaging Windows $PackageType v$Version via jpackage..." -ForegroundColor Cyan
jpackage `
    --type $PackageType `
    --name $AppName `
    --app-version $Version `
    --input $DistDir `
    --main-jar FinanceManagerWindows.jar `
    --main-class com.samiy.financemanager.desktop.MainKt `
    --icon (Join-Path $PSScriptRoot "src\main\resources\finmngr.ico") `
    --add-modules "java.base,java.desktop,java.instrument,java.logging,jdk.crypto.ec,jdk.httpserver,jdk.unsupported" `
    --jlink-options "--strip-debug --no-header-files --no-man-pages --strip-native-commands --compress=2" `
    --dest $JPackageOut
if ($LASTEXITCODE -ne 0) { throw "jpackage failed." }

if ($PackageType -eq "app-image") {
    if (Test-Path $InstallDir) {
        Remove-Item -LiteralPath $InstallDir -Recurse -Force
    }
    New-Item -ItemType Directory -Force -Path $InstallDir | Out-Null
    Copy-Item (Join-Path $AppImage "*") -Destination $InstallDir -Recurse -Force
    Write-Host "Installed Finance Manager v$Version to $InstallDir" -ForegroundColor Green
} else {
    $extension = if ($PackageType -eq "exe") { "*.exe" } else { "*.msi" }
    $package = Get-ChildItem -LiteralPath $JPackageOut -Filter $extension -File |
        Sort-Object LastWriteTime -Descending |
        Select-Object -First 1
    if (-not $package) { throw "jpackage did not create a $PackageType installer." }
    if ($PackageType -eq "exe") {
        Copy-Item -LiteralPath $package.FullName -Destination (Join-Path $RepoRoot "FinanceManager.exe") -Force
    }
    Write-Host "Created Windows $PackageType installer: $($package.FullName)" -ForegroundColor Green
}

if ($PackageType -eq "app-image") {
    # Refresh all Finance Manager shortcuts (Start Menu, Desktop, pinned Taskbar) so Windows picks up the new icon.
    $shortcutDirs = @(
        (Join-Path $env:APPDATA "Microsoft\Windows\Start Menu\Programs"),
        (Join-Path $env:APPDATA "Microsoft\Internet Explorer\Quick Launch\User Pinned\TaskBar"),
        (Join-Path $env:USERPROFILE "Desktop")
    )
    $ws = New-Object -ComObject WScript.Shell
    $exePath = Join-Path $InstallDir "FinanceManager.exe"
    foreach ($dir in $shortcutDirs) {
        if (-not (Test-Path $dir)) { continue }
        Get-ChildItem -LiteralPath $dir -Filter "*Finance*Manager*.lnk" -ErrorAction SilentlyContinue | ForEach-Object {
            $sc = $ws.CreateShortcut($_.FullName)
            $sc.TargetPath = $exePath
            $sc.IconLocation = "$exePath,0"
            $sc.Save()
            (Get-Item $_.FullName).LastWriteTime = Get-Date
            Write-Host "Refreshed shortcut icon: $($_.FullName)" -ForegroundColor Cyan
        }
    }
    $ie4 = Join-Path $env:SystemRoot "System32\ie4uinit.exe"
    if (Test-Path $ie4) { & $ie4 -show | Out-Null }
}
