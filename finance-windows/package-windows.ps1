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
$Version = "26.0.0"

# Prefer Temurin/Oracle JDK 21 for jpackage & jlink
$Jdk21Home = Get-ChildItem "C:\Program Files\Eclipse Adoptium","C:\Program Files\Java" -Directory -ErrorAction SilentlyContinue |
    Where-Object { $_.Name -match "jdk-21" } |
    Sort-Object Name -Descending |
    Select-Object -First 1 -ExpandProperty FullName
$JPackageExe = if ($Jdk21Home) { Join-Path $Jdk21Home "bin\jpackage.exe" } else { "jpackage" }
Write-Host "Using jpackage: $JPackageExe" -ForegroundColor Cyan

Write-Host "Running Windows checks, Room tests, visual regression tests, installDist & ProGuard shrink..." -ForegroundColor Cyan
$InstallOutRoot = Join-Path $WinBuildDir "install"
if ((Test-Path $InstallOutRoot) -and -not (Test-Path (Join-Path $InstallOutRoot "FinanceManagerWindows\bin\FinanceManagerWindows.bat"))) {
    Remove-Item -LiteralPath $InstallOutRoot -Recurse -Force
}
$GradleArgs = @("-p", $PSScriptRoot, "check", "installDist", "shrinkAppJars", "--no-daemon")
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

Add-Type -AssemblyName System.IO.Compression.FileSystem
function Strip-JarEntries([string]$Pattern, [scriptblock]$KeepPredicate) {
    Get-ChildItem -LiteralPath $DistDir -Filter $Pattern -File | ForEach-Object {
        $jarPath = $_.FullName
        $tmpPath = "$jarPath.tmp"
        $srcZip = [IO.Compression.ZipFile]::OpenRead($jarPath)
        $dstZip = [IO.Compression.ZipFile]::Open($tmpPath, [IO.Compression.ZipArchiveMode]::Create)
        $kept = 0
        $skipped = 0
        try {
            foreach ($entry in $srcZip.Entries) {
                if (& $KeepPredicate $entry.FullName) {
                    $dstEntry = $dstZip.CreateEntry($entry.FullName, [IO.Compression.CompressionLevel]::Optimal)
                    $inStream = $entry.Open()
                    $outStream = $dstEntry.Open()
                    try { $inStream.CopyTo($outStream) } finally {
                        $inStream.Dispose()
                        $outStream.Dispose()
                    }
                    $kept++
                } else {
                    $skipped++
                }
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
}

# Strip non-Windows-x64 Skiko native libraries (saves ~35 MB on Windows)
Strip-JarEntries "skiko-awt-runtime-all-*.jar" { param($n) ($n -like "META-INF/*") -or ($n -eq "icudtl.dat") -or ($n -like "skiko-windows-x64.*") }
# Strip non-Windows native libs from sqlite-bundled-jvm (keep Java classes + windows_x64 native binary)
Strip-JarEntries "sqlite-bundled-jvm-*.jar" {
    param($n)
    if ($n -like "natives/*") {
        return ($n -like "natives/windows_x64*") -or ($n -like "natives/windows-x64*")
    }
    return $true
}

Write-Host "Packaging Windows $PackageType v$Version via jpackage (JDK 21)..." -ForegroundColor Cyan
& $JPackageExe `
    --type $PackageType `
    --name $AppName `
    --app-version $Version `
    --input $DistDir `
    --main-jar FinanceManagerWindows.jar `
    --main-class com.samiy.financemanager.desktop.MainKt `
    --icon (Join-Path $PSScriptRoot "src\main\resources\finmngr.ico") `
    --add-modules "java.base,java.desktop,java.instrument,java.logging,java.prefs,java.sql,jdk.crypto.ec,jdk.httpserver,jdk.unsupported" `
    --jlink-options "--strip-debug --no-header-files --no-man-pages --strip-native-commands --compress=zip-6" `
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
