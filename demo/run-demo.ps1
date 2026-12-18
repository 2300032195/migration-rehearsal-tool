# Runs the three demo migrations on Windows PowerShell. Needs curl.exe (included in Windows 10/11).
# Usage:  $env:API_PASSWORD="change_me_api"; .\demo\run-demo.ps1
$base = if ($env:BASE_URL) { $env:BASE_URL } else { "http://localhost:8080" }
$user = if ($env:API_USERNAME) { $env:API_USERNAME } else { "admin" }
$pass = if ($env:API_PASSWORD) { $env:API_PASSWORD } else { "change_me_api" }
$dir = $PSScriptRoot

foreach ($file in "1-safe.sql", "2-risky.sql", "3-breaking.sql") {
    Write-Host "=== $file"
    $response = curl.exe -sS -u "${user}:${pass}" -H "X-Rehearsal-Client: demo" `
        -F "migration=@$dir\$file" -F "workload=@$dir\workload.sql" "$base/api/rehearsals"
    $id = ($response | ConvertFrom-Json).id
    if (-not $id) { Write-Host "Upload failed: $response"; exit 1 }
    Write-Host "Submitted as run $id, waiting..."
    do {
        Start-Sleep -Seconds 3
        $detail = curl.exe -sS -u "${user}:${pass}" "$base/api/rehearsals/$id" | ConvertFrom-Json
    } while ($detail.status -ne "COMPLETED" -and $detail.status -ne "FAILED")
    Write-Host "Status: $($detail.status)   Verdict: $($detail.verdict)"
    Write-Host "Report: $base/reports/$id"
}
