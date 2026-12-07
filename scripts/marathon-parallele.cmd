@echo off
rem Marathon du robot en parallele : plusieurs processus Java, chacun joue un lot de parties.
rem Usage : scripts\marathon-parallele.cmd [premiere] [derniere] [processus] [niveaux]
rem Par defaut : parties 1 a 20, 5 processus (un coeur laisse libre sur 6), 50 niveaux par partie.
rem Chaque lot ecrit dans marathon-<premiere partie du lot>.log, a la racine du projet.
setlocal enabledelayedexpansion

if "%~1"=="" (set FIRST=1) else (set FIRST=%~1)
if "%~2"=="" (set LAST=20) else (set LAST=%~2)
if "%~3"=="" (set WORKERS=5) else (set WORKERS=%~3)
if "%~4"=="" (set LEVELS=50) else (set LEVELS=%~4)

cd /d "%~dp0.."

set /a TOTAL=LAST-FIRST+1
set /a PER=(TOTAL+WORKERS-1)/WORKERS
echo Parties %FIRST% a %LAST%, %LEVELS% niveaux, %WORKERS% processus, %PER% parties maximum par processus.

rem Une seule compilation, avant les lancements, pour que les processus ne se genent pas dans target/.
call mvn -q test-compile
if errorlevel 1 (
	echo Echec de la compilation, marathon non lance.
	exit /b 1
)

set START=%FIRST%
:launch
if %START% GTR %LAST% goto done
set COUNT=%PER%
set /a END=START+COUNT-1
if %END% GTR %LAST% (
	set /a COUNT=LAST-START+1
	set END=%LAST%
)
echo Lancement des parties %START% a !END! dans marathon-%START%.log
rem Priorite inferieure a la normale : Windows reste utilisable. Pas de JaCoCo : inutile ici.
start "Marathon parties %START%+" /belownormal /min cmd /c "mvn -q test -Djacoco.skip=true -Dtest=GeneratedMarathonTest -Dsurefire.failIfNoSpecifiedTests=false -Dmarathon.first=%START% -Dmarathon.parties=!COUNT! -Dmarathon.levels=%LEVELS% > marathon-%START%.log 2>&1"
set /a START=START+COUNT
rem Decalage de 20 s : chaque processus passe les phases de preparation de Maven seul.
if %START% LEQ %LAST% ping -n 21 127.0.0.1 > nul
goto launch

:done
echo Tous les lots sont lances. Bilan : findstr /C:"MARATHON partie" marathon-*.log
endlocal
