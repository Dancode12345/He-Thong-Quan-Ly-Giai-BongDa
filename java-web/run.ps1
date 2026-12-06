param([ValidateRange(1024,65535)][int]$Port)
$ErrorActionPreference = 'Stop'
if ($PSBoundParameters.ContainsKey('Port')) {
    & (Join-Path $PSScriptRoot 'run.cmd') "-Dfootball.port=$Port"
} else {
    & (Join-Path $PSScriptRoot 'run.cmd')
}
exit $LASTEXITCODE
