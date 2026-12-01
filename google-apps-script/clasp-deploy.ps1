param(
    [string]$DeploymentId = "",
    [string]$Description = "v3.6 automated deploy"
)

$ErrorActionPreference = "Stop"
$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $scriptDir

Write-Host "Validating JavaScript syntax of androidscript.gs..."
node -e "const fs = require('fs'), vm = require('vm'); new vm.Script(fs.readFileSync('./androidscript.gs', 'utf8')); console.log('Syntax OK');"
if ($LASTEXITCODE -ne 0) { throw "Syntax check failed for androidscript.gs" }

if (-not (Test-Path ".\.clasp.json")) {
    throw "Missing google-apps-script\.clasp.json. Copy .clasp.json.example to .clasp.json and set your scriptId."
}

$claspCmd = Get-Command clasp -ErrorAction SilentlyContinue
if (-not $claspCmd) {
    throw "clasp CLI not found. Install via: npm install -g @google/clasp && clasp login"
}

Write-Host "Pushing Apps Script sources via clasp..."
clasp push --force
if ($LASTEXITCODE -ne 0) { throw "clasp push failed" }

if ($DeploymentId -ne "") {
    Write-Host "Redeploying Web App deployment $DeploymentId..."
    clasp deploy -i $DeploymentId -d $Description
} else {
    Write-Host "Creating new versioned deployment..."
    clasp deploy -d $Description
}
