# Sauvegarde les sessions Claude Code et la mémoire de ce poste (Windows)
# dans le dépôt PRIVÉ ladybug-memoire-privee, puis commit et push.
#
# Usage (depuis la racine du dépôt ladybug) :
#   powershell -File .claude\skills\ladybug-modernisation\scripts\sauvegarde-sessions.ps1 [-NoGit]
#
# Variables d'environnement facultatives : LADYBUG_PRIVE, LADYBUG_SESSIONS
# NON TESTÉ sous Windows : si le dossier des sessions n'est pas trouvé,
# regarder dans $HOME\.claude\projects et passer LADYBUG_SESSIONS.
param([switch]$NoGit)
$ErrorActionPreference = 'Stop'
# Affichage des accents dans la console
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8

$prive = if ($env:LADYBUG_PRIVE) { $env:LADYBUG_PRIVE } else { Join-Path (Split-Path (Get-Location) -Parent) 'ladybug-memoire-privee' }
# Claude Code nomme le dossier d'après le chemin du projet : ":", "\", "/" et "." deviennent "-"
$slug = (Get-Location).Path -replace '[:\\/.]', '-'
$sessions = if ($env:LADYBUG_SESSIONS) { $env:LADYBUG_SESSIONS } else { Join-Path $HOME ".claude\projects\$slug" }

if (-not (Test-Path $prive))    { throw "Dépôt privé introuvable : $prive" }
if (-not (Test-Path $sessions)) { throw "Dossier de sessions introuvable : $sessions" }
New-Item -ItemType Directory -Force -Path (Join-Path $prive 'sessions'), (Join-Path $prive 'memoire-pc') | Out-Null

if (-not $NoGit) { git -C $prive pull -q --rebase --autostash }

$nouvelles = 0
foreach ($f in Get-ChildItem $sessions -Filter *.jsonl) {
  $id8 = $f.BaseName.Substring(0, 8)
  $existant = Get-ChildItem (Join-Path $prive 'sessions') -Filter "pc_*_$id8.jsonl.gz" | Select-Object -First 1
  if ($existant -and $f.LastWriteTime -le $existant.LastWriteTime) { continue }
  if ($existant) { Remove-Item $existant.FullName }
  $cible = Join-Path $prive ("sessions\pc_{0}_{1}.jsonl.gz" -f $f.LastWriteTime.ToString('yyyy-MM-dd'), $id8)
  $in  = [IO.File]::OpenRead($f.FullName)
  $out = [IO.File]::Create($cible)
  $gz  = New-Object IO.Compression.GzipStream($out, [IO.Compression.CompressionLevel]::Optimal)
  $in.CopyTo($gz); $gz.Dispose(); $out.Dispose(); $in.Dispose()
  $nouvelles++
}

$mem = Join-Path $sessions 'memory'
if (Test-Path $mem) { Copy-Item (Join-Path $mem '*.md') (Join-Path $prive 'memoire-pc') -Force }

Write-Host "Sessions copiées ou mises à jour : $nouvelles (poste : pc)"

if (-not $NoGit) {
  git -C $prive add -A
  git -C $prive diff --cached --quiet
  if ($LASTEXITCODE -eq 0) { Write-Host 'Rien de nouveau à enregistrer.' }
  else {
    git -C $prive commit -q -m ("Sauvegarde des sessions (pc, {0})" -f (Get-Date -Format 'yyyy-MM-dd'))
    git -C $prive push -q
    Write-Host 'Dépôt privé mis à jour.'
  }
}
