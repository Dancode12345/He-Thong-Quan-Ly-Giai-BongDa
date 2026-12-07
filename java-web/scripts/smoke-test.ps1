param([string]$BaseUrl = 'http://localhost:8080/football')
$ErrorActionPreference = 'Stop'
$health = Invoke-RestMethod "$BaseUrl/api/health"
if ($health.status -ne 'ok' -or $health.tables -ne 23 -or -not $health.resultReview) { throw 'SQL Server schema chưa sẵn sàng (cần migration 07)' }
foreach ($route in @('/home','/competitions','/teams','/fixtures','/results','/statistics','/news','/regulations','/standings')) {
  $result = Invoke-WebRequest "$BaseUrl$route" -UseBasicParsing
  if ($result.StatusCode -ne 200) { throw "Lỗi $route" }
  Write-Host "OK $route"
}
foreach ($item in @(@{Path='/teams?season=-1';Code=400;Method='GET'},@{Path='/manage';Code=403;Method='GET'},@{Path='/teams';Code=405;Method='POST'},@{Path='/WEB-INF/views/list.jsp';Code=404;Method='GET'})) {
  $status = 0
  try { $status = (Invoke-WebRequest "$BaseUrl$($item.Path)" -Method $item.Method -UseBasicParsing).StatusCode }
  catch { if ($_.Exception.Response) { $status = [int]$_.Exception.Response.StatusCode } else { throw } }
  if ($status -ne $item.Code) { throw "Lỗi kiểm tra $($item.Path): $status" }
  Write-Host "OK $($item.Method) $($item.Path): $status"
}
Write-Host 'Smoke test nền tảng hoàn tất.'
