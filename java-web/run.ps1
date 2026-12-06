param([ValidateRange(1024,65535)][int]$Port = 8080)
$ErrorActionPreference = 'Stop'
& (Join-Path $PSScriptRoot 'run.cmd') "-Dfootball.port=$Port"
exit $LASTEXITCODE
