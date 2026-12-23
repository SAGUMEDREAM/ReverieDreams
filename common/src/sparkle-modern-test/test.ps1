param([string]$AsmJar)
$ErrorActionPreference='Stop'
$ProgressPreference='SilentlyContinue'
$repoRoot=(Get-Location).Path
$reportRoot=Join-Path $repoRoot '.agent/workspaces/npc-action-clock-1220/data'
[IO.Directory]::CreateDirectory($reportRoot)|Out-Null
$testRoot=Join-Path 'E:/Temp/reverie-dreams-tests' ('npc-action-clock-'+[Guid]::NewGuid().ToString('N'))
$classes=Join-Path $testRoot 'classes'
try {
    [IO.Directory]::CreateDirectory($classes)|Out-Null
    if(!$AsmJar){
        $gradleCache=$env:GRADLE_USER_HOME
        if(!$gradleCache){$gradleCache=Join-Path $env:USERPROFILE '.gradle'}
        $AsmJar=(Get-ChildItem (Join-Path $gradleCache 'caches/modules-2/files-2.1/org.ow2.asm/asm/9.10.1') -Recurse -Filter asm-9.10.1.jar | Select-Object -First 1).FullName
    }
    if(!$AsmJar){throw 'Pass -AsmJar pointing to ASM 9.10.1'}
    $core=Join-Path $repoRoot 'fabric/build/sparkle-modern/dependencies'
    & javac -encoding UTF-8 -cp "$AsmJar;$core/*" -d $classes (Join-Path $repoRoot 'common/src/main/java/cc/thonly/reverie_dreams/client/compat/ysm/NPCActionClock.java') (Join-Path $repoRoot 'common/src/sparkle-modern-test/java/ClockTestAgent.java') (Join-Path $repoRoot 'common/src/sparkle-modern-test/java/ClockRegression.java') 2>&1 | Out-File (Join-Path $reportRoot 'javac.log') -Encoding utf8
    if($LASTEXITCODE -ne 0){throw 'Clock regression compilation failed; see javac.log'}
    $manifest=Join-Path $testRoot 'manifest.mf'
    [IO.File]::WriteAllText($manifest,"Premain-Class: ClockTestAgent`n`n",(New-Object Text.UTF8Encoding $false))
    $agent=Join-Path $testRoot 'clock-test-agent.jar'
    & jar cfm $agent $manifest -C $classes .
    if($LASTEXITCODE -ne 0){throw 'Agent packaging failed'}
    foreach($loader in @('fabric','neoforge')){
        $core=Join-Path $repoRoot "$loader/build/sparkle-modern/dependencies"
        $ErrorActionPreference="Continue"; & java "-javaagent:$agent" -cp "$classes;$AsmJar;$core/*" ClockRegression 2>&1 | Out-File (Join-Path $reportRoot "$loader-core.log") -Encoding utf8
        $code=$LASTEXITCODE; $ErrorActionPreference="Stop"; if($code -ne 0){throw "$loader actual-core regression failed; see $loader-core.log"}
        Get-Content (Join-Path $reportRoot "$loader-core.log")
    }
} finally {
    $resolved=[IO.Path]::GetFullPath($testRoot)
    $allowed=[IO.Path]::GetFullPath('E:/Temp/reverie-dreams-tests')+[IO.Path]::DirectorySeparatorChar
    if(!$resolved.StartsWith($allowed,[StringComparison]::OrdinalIgnoreCase)){throw 'Unsafe cleanup path'}
    if(Test-Path -LiteralPath $resolved){
        if((Get-Item -LiteralPath $resolved).Attributes -band [IO.FileAttributes]::ReparsePoint){throw 'Unexpected test root link'}
        if(Get-ChildItem -LiteralPath $resolved -Recurse -Force | Where-Object {$_.Attributes -band [IO.FileAttributes]::ReparsePoint}){throw 'Unexpected test directory link'}
        Remove-Item -LiteralPath $resolved -Recurse -Force
    }
    [IO.File]::WriteAllText((Join-Path $reportRoot 'cleanup.txt'),"Test JVMs ran synchronously and exited. Temporary agent/classes removed: $resolved. Exists: $([IO.Directory]::Exists($resolved))",(New-Object Text.UTF8Encoding $false))
}
