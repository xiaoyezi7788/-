$ErrorActionPreference = "Stop"

$pids = @()

try {
    $pids = Get-NetTCPConnection -LocalPort 8080 -State Listen -ErrorAction Stop |
        Select-Object -ExpandProperty OwningProcess -Unique
} catch {
    $pids = @()
}

if (!$pids -or $pids.Count -eq 0) {
    "No listening process found on port 8080."
    exit 0
}

foreach ($procId in $pids) {
    try {
        Stop-Process -Id $procId -Force -ErrorAction Stop
        "Stopped process PID=$procId"
    } catch {
        "Failed to stop PID=${procId}: $($_.Exception.Message)"
    }
}
