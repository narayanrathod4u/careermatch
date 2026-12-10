param(
    [ValidateSet("run", "test")]
    [string]$Mode = "run"
)

$ErrorActionPreference = "Stop"
$root = $PSScriptRoot
$pythonDirectory = Join-Path $root "python-backend"
$pythonExecutable = Join-Path $pythonDirectory ".venv\Scripts\python.exe"
$aiHealthUrl = "http://127.0.0.1:8001/api/ai/health"
$ownsPythonProcess = $false
$pythonProcess = $null
$exitCode = 1

function Stop-ProcessTree {
    param([int]$ProcessId)

    $children = @(Get-CimInstance Win32_Process -Filter "ParentProcessId = $ProcessId" -ErrorAction SilentlyContinue)
    foreach ($child in $children) {
        Stop-ProcessTree -ProcessId $child.ProcessId
    }

    Stop-Process -Id $ProcessId -ErrorAction SilentlyContinue
}

if (-not (Test-Path $pythonExecutable)) {
    throw "Python environment not found at $pythonExecutable. Create it and install python-backend\requirements.txt; see python-backend\README.md."
}

if ($Mode -eq "test") {
    Push-Location (Join-Path $root "backend-java")
    try {
        & .\mvnw.cmd test
        $exitCode = $LASTEXITCODE
    }
    finally {
        Pop-Location
    }

    if ($exitCode -ne 0) {
        exit $exitCode
    }

    Push-Location $pythonDirectory
    try {
        & $pythonExecutable -m pytest tests
        $exitCode = $LASTEXITCODE
    }
    finally {
        Pop-Location
    }

    exit $exitCode
}

$publicListener = Get-NetTCPConnection -LocalPort 8080 -State Listen -ErrorAction SilentlyContinue
if ($publicListener) {
    try {
        $appHealth = Invoke-RestMethod -Uri "http://127.0.0.1:8080/api/health" -TimeoutSec 3
        $aiHealth = Invoke-RestMethod -Uri "http://127.0.0.1:8080/api/ai/health" -TimeoutSec 3
        if ($appHealth.service -eq "careermatch-backend" -and $appHealth.status -eq "UP" -and $aiHealth.status -eq "ok") {
            Write-Host "CareerMatch is already running on http://localhost:8080 with its AI service ready."
            exit 0
        }
    }
    catch {
        throw "Port 8080 is already in use. Stop its current app before starting CareerMatch."
    }

    throw "Port 8080 is serving a different or incomplete app. Stop it before starting CareerMatch."
}

$aiIsReady = $false
try {
    try {
        $health = Invoke-RestMethod -Uri $aiHealthUrl -TimeoutSec 2
        $aiIsReady = $health.status -eq "ok"
    }
    catch {
        $listener = Get-NetTCPConnection -LocalPort 8001 -State Listen -ErrorAction SilentlyContinue
        if ($listener) {
            throw "Port 8001 is occupied, but the listener is not a healthy CareerMatch AI service."
        }
    }

    if (-not $aiIsReady) {
        $pythonProcess = Start-Process `
            -FilePath $pythonExecutable `
            -ArgumentList @("-m", "uvicorn", "app.main:app", "--host", "127.0.0.1", "--port", "8001") `
            -WorkingDirectory $pythonDirectory `
            -NoNewWindow `
            -PassThru
        $ownsPythonProcess = $true

        for ($attempt = 0; $attempt -lt 30; $attempt++) {
            if ($pythonProcess.HasExited) {
                throw "Python AI service exited during startup with code $($pythonProcess.ExitCode)."
            }

            try {
                $health = Invoke-RestMethod -Uri $aiHealthUrl -TimeoutSec 2
                if ($health.status -eq "ok") {
                    $aiIsReady = $true
                    break
                }
                Start-Sleep -Seconds 1
            }
            catch {
                Start-Sleep -Seconds 1
            }
        }

        if (-not $aiIsReady) {
            throw "Python AI service did not become healthy at $aiHealthUrl within 30 seconds."
        }
    }

    Write-Host "CareerMatch AI service is ready at http://127.0.0.1:8001 (private worker)."
    Write-Host "CareerMatch website and APIs are served on http://localhost:8080."

    Push-Location (Join-Path $root "backend-java")
    try {
        & .\mvnw.cmd spring-boot:run
        $exitCode = $LASTEXITCODE
    }
    finally {
        Pop-Location
    }
}
finally {
    if ($ownsPythonProcess -and $pythonProcess -and -not $pythonProcess.HasExited) {
        Stop-ProcessTree -ProcessId $pythonProcess.Id
        $pythonProcess.WaitForExit()
    }
}

exit $exitCode
