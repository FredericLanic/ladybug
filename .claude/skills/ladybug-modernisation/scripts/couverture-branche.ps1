# Couverture des classes touchées par la branche, avant de pousser (règle « Sonar à chaque PR »).
#
# Sonar refuse une PR si le nouveau code est couvert à moins de 80 % (lignes et branches
# ensemble). Une classe déplacée ou renommée compte entièrement comme du nouveau code.
# Ce script relit le rapport JaCoCo du dernier build et signale, parmi les classes de
# src/main ajoutées, modifiées ou déplacées depuis develop, celles qui sont sous le seuil.
#
# Usage, depuis la racine du dépôt, après « mvn clean verify » :
#   powershell -ExecutionPolicy Bypass -File .claude\skills\ladybug-modernisation\scripts\couverture-branche.ps1 [-Seuil 80]
# Code de sortie : 0 si tout est au-dessus du seuil, 1 sinon, 2 si le rapport manque.
# Version Mac : couverture-branche.sh

param([int]$Seuil = 80)

# D'abord le rapport agrégé de swing (parties complètes comprises), puis les rapports de chaque
# module, pour les classes absentes de l'agrégé (modules dont le desktop ne dépend pas)
$rapports = @(Get-ChildItem -Path 'modules/*/target/site/jacoco-aggregate/jacoco.csv' -ErrorAction SilentlyContinue)
$rapports += @(Get-ChildItem -Path 'modules/*/target/site/jacoco/jacoco.csv', 'target/site/jacoco/jacoco.csv' -ErrorAction SilentlyContinue)
if ($rapports.Count -eq 0) {
	Write-Output "Rapport JaCoCo absent (modules/<module>/target/site/jacoco/jacoco.csv) : lancez d'abord « mvn clean verify »."
	exit 2
}

$base = git merge-base develop HEAD
if ($LASTEXITCODE -ne 0) { exit 2 }
$fichiers = @(git diff --name-only --diff-filter=AMR $base -- '*src/main/java/*.java')
if ($fichiers.Count -eq 0) {
	Write-Output 'Aucune classe de src/main touchée depuis develop.'
	exit 0
}

# <module>/src/main/java/com/kycox/x/Y.java -> clé « com.kycox.x,Y »
$touches = @{}
foreach ($f in $fichiers) {
	$chemin = $f -replace '^(.*/)?src/main/java/', '' -replace '\.java$', ''
	$morceaux = $chemin -split '/'
	$cle = ($morceaux[0..($morceaux.Count - 2)] -join '.') + ',' + $morceaux[-1]
	$touches[$cle] = @{ Manque = 0; Couvert = 0 }
}

# Rapport JaCoCo : GROUP,PACKAGE,CLASS,INSTRUCTION_MISSED,INSTRUCTION_COVERED,BRANCH_MISSED,BRANCH_COVERED,LINE_MISSED,LINE_COVERED,...
# Une classe déjà lue n'est pas recomptée : le premier rapport qui la contient fait foi
$lues = @{}
foreach ($ligne in ($rapports | ForEach-Object { Import-Csv $_.FullName })) {
	$unique = $ligne.PACKAGE + ',' + $ligne.CLASS
	if ($lues.ContainsKey($unique)) { continue }
	$lues[$unique] = $true
	$nom = $ligne.CLASS -replace '\..*$', ''  # les classes internes (Outer.Inner) comptent avec leur classe
	$cle = $ligne.PACKAGE + ',' + $nom
	if ($touches.ContainsKey($cle)) {
		$touches[$cle].Manque += [int]$ligne.BRANCH_MISSED + [int]$ligne.LINE_MISSED
		$touches[$cle].Couvert += [int]$ligne.BRANCH_COVERED + [int]$ligne.LINE_COVERED
	}
}

$echecs = 0
foreach ($cle in $touches.Keys) {
	$classe = ($cle -split ',')[1]
	$c = $touches[$cle]
	$total = $c.Manque + $c.Couvert
	if ($total -eq 0) {
		Write-Output "  ?     $classe : absente du rapport (interface, ou build à relancer)"
		continue
	}
	$taux = 100 * $c.Couvert / $total
	if ($taux -lt $Seuil) {
		Write-Output ('  KO {0,5:N1} %  {1} : {2} lignes ou branches non couvertes' -f $taux, $classe, $c.Manque)
		$echecs++
	} else {
		Write-Output ('  ok {0,5:N1} %  {1}' -f $taux, $classe)
	}
}

if ($echecs -gt 0) {
	Write-Output "$echecs classe(s) sous $Seuil % : ajoutez les tests (catch et cas d'erreur compris) avant de pousser."
	exit 1
}
Write-Output "Toutes les classes touchées sont couvertes à $Seuil % au moins."
