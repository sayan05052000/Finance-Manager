param(
    [string]$DeploymentId = "",
    [string]$Description = "v7.12 MF reversal fix"
)

$ErrorActionPreference = "Stop"
$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $scriptDir
$sourceFile = Join-Path $scriptDir "androidscript.gs"

Write-Host "Validating JavaScript syntax of androidscript.gs..."
node -e "const fs = require('fs'), vm = require('vm'); new vm.Script(fs.readFileSync('./androidscript.gs', 'utf8')); console.log('Syntax OK');"
if ($LASTEXITCODE -ne 0) { throw "Syntax check failed for androidscript.gs" }

if (-not (Test-Path ".\.clasp.json")) {
    throw "Missing google-apps-script\.clasp.json. Copy .clasp.json.example to .clasp.json and set your scriptId."
}
if (-not (Test-Path ".\appsscript.json")) {
    throw "Missing google-apps-script\appsscript.json manifest."
}

$claspCmd = Get-Command clasp -ErrorAction SilentlyContinue
if (-not $claspCmd) {
    throw "clasp CLI not found. Install via: npm install -g @google/clasp && clasp login"
}

$deployRoot = Join-Path $env:TEMP ("FinanceManagerAppsScript-" + [Guid]::NewGuid().ToString("N"))
New-Item -ItemType Directory -Path $deployRoot | Out-Null
try {
    Copy-Item -LiteralPath (Join-Path $scriptDir "appsscript.json") -Destination $deployRoot
    Copy-Item -LiteralPath (Join-Path $scriptDir ".clasp.json") -Destination $deployRoot
    Copy-Item -LiteralPath $sourceFile -Destination (Join-Path $deployRoot "Combined.js")

    Push-Location $deployRoot
    try {
        Write-Host "Pushing merged Apps Script source via clasp..."
        clasp push --force
        if ($LASTEXITCODE -ne 0) { throw "clasp push failed" }

        if ($DeploymentId -ne "") {
            Write-Host "Redeploying Web App deployment $DeploymentId..."
            clasp deploy -i $DeploymentId -d $Description
        } else {
            Write-Host "Creating new versioned deployment..."
            clasp deploy -d $Description
        }
        if ($LASTEXITCODE -ne 0) { throw "clasp deployment failed" }
    } finally {
        Pop-Location
    }
} finally {
    Remove-Item -LiteralPath $deployRoot -Recurse -Force
}
