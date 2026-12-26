# Launch all three services for local Full Stack development on Windows
$root = Split-Path -Parent $MyInvocation.MyCommand.Path
$pythonExe = Join-Path (Split-Path -Parent $root) "cancer_detection\.venv\Scripts\python.exe"

if (-not (Test-Path $pythonExe)) {
    $pythonExe = "python"
}

Write-Host "1. Starting Python AI Inference Microservice (port 8000)..." -ForegroundColor Cyan
Start-Process powershell -ArgumentList "-NoExit", "-Command", "cd '$root\ai-service'; `$env:PYTHONPATH='.'; & '$pythonExe' -m app.main"

Write-Host "2. Starting Spring Boot Backend (port 8080)..." -ForegroundColor Green
Start-Process powershell -ArgumentList "-NoExit", "-Command", "cd '$root\backend'; mvn spring-boot:run"

Write-Host "3. Starting React Vite Frontend (port 5173)..." -ForegroundColor Yellow
Start-Process powershell -ArgumentList "-NoExit", "-Command", "cd '$root\frontend'; npm run dev"

Write-Host "`nAll services launched! Open http://localhost:5173 in your browser." -ForegroundColor White

