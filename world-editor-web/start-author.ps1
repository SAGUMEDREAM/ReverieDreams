param([int]$Port=3210,[string]$Source,[switch]$NoBrowser)
$ErrorActionPreference='Stop'
$repoRoot=Split-Path -Parent $PSScriptRoot
if($Source){$env:GENSOYO_EDITOR_SOURCE=[IO.Path]::GetFullPath($Source)}
if(-not $env:GENSOYO_EDITOR_SOURCE){$env:GENSOYO_EDITOR_SOURCE=Join-Path $repoRoot '.agent\workspaces\gensokyo-author\source'}
$env:HOST='127.0.0.1'
$env:PORT=[string]$Port
$nodeCommand=Get-Command node -ErrorAction SilentlyContinue
if(-not $nodeCommand){throw '未找到 Node.js，请安装 Node.js 22 或更新版本并加入 PATH。'}
$serverArgs=@((Join-Path $PSScriptRoot 'server.mjs'))
if(-not $NoBrowser){$serverArgs+='--open-author'}
& $nodeCommand.Source @serverArgs
exit $LASTEXITCODE
