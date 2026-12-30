# Run from the isolated project root. Wait before starting even the wrapper JVM.
# The independent settings gate also counts IDEA and direct Gradle invocations.
$ErrorActionPreference = 'Stop'
if (!(Test-Path -LiteralPath './gradlew.bat' -PathType Leaf)) {
    throw 'Run queued-gradle.ps1 from the project root containing gradlew.bat.'
}
$directory = Join-Path $HOME '.gradle/reverie-dreams'
[IO.Directory]::CreateDirectory($directory) | Out-Null
$lease = $null
$waiting = $false
$timer = [Diagnostics.Stopwatch]::StartNew()
$ticketName = '{0:D20}-{1:N}.wait' -f [DateTime]::UtcNow.Ticks, [Guid]::NewGuid()
$ticketPath = Join-Path $directory $ticketName
$ticket = [IO.FileStream]::new($ticketPath, [IO.FileMode]::CreateNew, [IO.FileAccess]::ReadWrite,
    [IO.FileShare]::None, 1, [IO.FileOptions]::DeleteOnClose)
try {
    while (!$lease) {
        # Only the oldest live waiter competes for a slot. Ignore orphaned
        # tickets after a power loss; a live owner's exclusive handle denies read.
        $first = $true
        foreach ($path in [IO.Directory]::GetFiles($directory, '*.wait')) {
            if ([string]::CompareOrdinal([IO.Path]::GetFileName($path), $ticketName) -ge 0) { continue }
            try {
                [IO.File]::OpenRead($path).Dispose()
            } catch [IO.FileNotFoundException] {
                continue
            } catch [IO.IOException] {
                if (($_.Exception.GetBaseException().HResult -band 0xffff) -ne 32) { throw }
                $first = $false
                break
            }
        }
        if ($first) {
            foreach ($slot in 1, 2) {
                try {
                    $lease = [IO.File]::Open((Join-Path $directory "launcher-$slot.lock"),
                        [IO.FileMode]::OpenOrCreate, [IO.FileAccess]::ReadWrite, [IO.FileShare]::None)
                    break
                } catch [IO.IOException] {
                    if (($_.Exception.GetBaseException().HResult -band 0xffff) -ne 32) { throw }
                }
            }
        }
        if (!$lease) {
            if (!$waiting) {
                Write-Host '[Reverie] Waiting in the Gradle launcher queue...'
                $waiting = $true
            }
            if ($timer.Elapsed.TotalMinutes -ge 30) { throw 'Gradle launcher queue timed out after 30 minutes.' }
            Start-Sleep -Milliseconds 500
        }
    }
    $ticket.Dispose()
    Write-Host "[Reverie] Launcher $slot acquired after $([int]$timer.Elapsed.TotalSeconds)s"
    .\gradlew.bat @args
    exit $LASTEXITCODE
} finally {
    $ticket.Dispose()
    if ($lease) { $lease.Dispose() }
}
