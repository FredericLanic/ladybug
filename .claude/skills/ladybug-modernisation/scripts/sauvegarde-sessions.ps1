# Synchronise la mémoire de Claude avec les autres postes et sauvegarde les sessions
# Claude Code de ce poste (Windows) dans le dépôt PRIVÉ ladybug-memoire-privee,
# puis commit et push.
#
# Usage (depuis la racine du dépôt ladybug) :
#   powershell -File .claude\skills\ladybug-modernisation\scripts\sauvegarde-sessions.ps1 [-Arrivee] [-NoGit]
#     -Arrivee : en arrivant sur le poste, synchronise seulement la mémoire (pas les sessions)
#     -NoGit   : ni pull, ni commit, ni push
#
# Mémoire : un seul dossier memoire\, commun à tous les postes. Pour chaque fiche, on compare
# la copie locale et celle du dépôt à leur état lors de la dernière synchronisation de ce
# poste (commit noté dans <sessions>\.memoire-commit) : le côté qui a changé l'emporte.
# Si les deux ont changé, la copie locale est gardée et le conflit est signalé
# (l'autre version reste dans l'historique Git). Sans synchronisation précédente,
# le dépôt l'emporte. Une fiche supprimée n'est pas supprimée ailleurs.
#
# Variables d'environnement facultatives : LADYBUG_PRIVE, LADYBUG_SESSIONS
param([switch]$Arrivee, [switch]$NoGit)
$ErrorActionPreference = 'Stop'
# Affichage des accents dans la console
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8

# Garde-fou : ne synchroniser que la mémoire du projet Ladybug (pas celle d'un autre projet)
if (-not ((Test-Path pom.xml) -and (Select-String -Path pom.xml -Pattern 'com.kycox' -SimpleMatch -Quiet) -and (Test-Path .claude\skills\ladybug-modernisation))) {
  throw "Lancez ce script depuis la racine du dépôt ladybug (dossier courant : $((Get-Location).Path))"
}

$prive = if ($env:LADYBUG_PRIVE) { $env:LADYBUG_PRIVE } else { Join-Path (Split-Path (Get-Location) -Parent) 'ladybug-memoire-privee' }
# Claude Code nomme le dossier d'après le chemin du projet : ":", "\", "/" et "." deviennent "-"
$slug = (Get-Location).Path -replace '[:\\/.]', '-'
$sessions = if ($env:LADYBUG_SESSIONS) { $env:LADYBUG_SESSIONS } else { Join-Path $HOME ".claude\projects\$slug" }

if (-not (Test-Path $prive))    { throw "Dépôt privé introuvable : $prive" }
if (-not (Test-Path $sessions)) { throw "Dossier de sessions introuvable : $sessions" }
$local  = Join-Path $sessions 'memory'
$commun = Join-Path $prive 'memoire'
$marque = Join-Path $sessions '.memoire-commit'
New-Item -ItemType Directory -Force -Path (Join-Path $prive 'sessions'), $commun, $local | Out-Null

if (-not $NoGit) { git -C $prive pull -q --rebase --autostash; if ($LASTEXITCODE) { throw 'git pull a échoué' } }

# --- Mémoire --------------------------------------------------------------
$base = $null
if (Test-Path $marque) {
  $base = (Get-Content $marque -Raw).Trim()
  git -C $prive cat-file -e "$base^{commit}" 2>$null
  if ($LASTEXITCODE) { $base = $null }
}

# Contenu d'une fiche sans les fins de ligne Windows (CRLF), $null si absente
function Read-Fiche($chemin) { if (Test-Path $chemin) { ([IO.File]::ReadAllText($chemin)) -replace "`r", '' } else { $null } }
function Read-Base($nom) {
  if (-not $base) { return $null }
  $texte = git -C $prive show "${base}:memoire/$nom" 2>$null
  if ($LASTEXITCODE) { return $null }
  (($texte -join "`n") + "`n") -replace "`r", ''
}

$versLocal = 0; $versCommun = 0; $conflits = @()
$noms = @(Get-ChildItem $local, $commun -Filter *.md -File | Select-Object -ExpandProperty Name | Sort-Object -Unique)
foreach ($nom in $noms) {
  $l = Join-Path $local $nom; $c = Join-Path $commun $nom
  $tl = Read-Fiche $l; $tc = Read-Fiche $c
  if ($tl -ceq $tc) { continue }
  if ($null -eq $tc) { Copy-Item $l $c -Force; $versCommun++; continue }
  if ($null -eq $tl) { Copy-Item $c $l -Force; $versLocal++; continue }
  $tb = Read-Base $nom
  if (-not $base -or ($null -ne $tb -and $tl.TrimEnd() -ceq $tb.TrimEnd())) {
    Copy-Item $c $l -Force; $versLocal++                  # seul le dépôt a changé
  } elseif ($null -ne $tb -and $tc.TrimEnd() -ceq $tb.TrimEnd()) {
    Copy-Item $l $c -Force; $versCommun++                 # seul ce poste a changé
  } else {
    Copy-Item $l $c -Force; $conflits += $nom             # les deux ont changé : ce poste l'emporte
  }
}
Write-Host "Mémoire : $versLocal fiche(s) reçue(s), $versCommun envoyée(s) (poste : pc)"
if ($conflits) { Write-Host "ATTENTION, fiches modifiées sur les deux postes (version locale gardée, l'autre est dans l'historique Git) : $($conflits -join ', ')" }

# --- Sessions -------------------------------------------------------------
if (-not $Arrivee) {
  $nouvelles = 0
  foreach ($f in Get-ChildItem $sessions -Filter *.jsonl) {
    $id8 = $f.BaseName.Substring(0, 8)
    $existant = Get-ChildItem (Join-Path $prive 'sessions') -Filter "pc_*_$id8.jsonl.gz" | Select-Object -First 1
    if ($existant -and $f.LastWriteTime -le $existant.LastWriteTime) { continue }
    if ($existant) { Remove-Item $existant.FullName }
    $cible = Join-Path $prive ("sessions\pc_{0}_{1}.jsonl.gz" -f $f.LastWriteTime.ToString('yyyy-MM-dd'), $id8)
    $in  = [IO.File]::Open($f.FullName, 'Open', 'Read', 'ReadWrite')
    $out = [IO.File]::Create($cible)
    $gz  = New-Object IO.Compression.GzipStream($out, [IO.Compression.CompressionLevel]::Optimal)
    $in.CopyTo($gz); $gz.Dispose(); $out.Dispose(); $in.Dispose()
    $nouvelles++
  }
  Write-Host "Sessions copiées ou mises à jour : $nouvelles (poste : pc)"
}

# --- Enregistrement -------------------------------------------------------
if (-not $NoGit) {
  git -C $prive add -A
  git -C $prive diff --cached --quiet
  if ($LASTEXITCODE -eq 0) { Write-Host 'Rien de nouveau à enregistrer.' }
  else {
    $quoi = if ($Arrivee) { 'Mémoire' } else { 'Sauvegarde des sessions' }
    git -C $prive commit -q -m ("{0} (pc, {1})" -f $quoi, (Get-Date -Format 'yyyy-MM-dd'))
    git -C $prive push -q
    if ($LASTEXITCODE) { throw 'git push a échoué' }
    Write-Host 'Dépôt privé mis à jour.'
  }
  git -C $prive rev-parse HEAD | Set-Content $marque
}
