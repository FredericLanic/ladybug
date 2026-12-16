# Aide-mémoire des commandes de Ladybug

Toutes les commandes utiles du projet, en un seul endroit. Elles se lancent **depuis la racine du dépôt `ladybug`**.
Quand la commande diffère entre les deux postes, la version **PC** (PowerShell) et la version **Mac** (bash) sont données côte à côte.
Le détail des options du jeu reste dans [outils-et-options.md](outils-et-options.md), l'installation d'un nouveau PC dans [demarrage-windows.md](demarrage-windows.md).

## 1. Java 21

Le projet se construit en **Java 21** (au-delà, Lombok casse la compilation).

| Poste | Commande |
|---|---|
| PC | rien à faire : le `java` du PATH est le JDK 21 |
| PC (pour forcer) | `$env:JAVA_HOME = 'C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot'` |
| Mac (à chaque terminal) | `export JAVA_HOME=$(/usr/libexec/java_home -v 21)` |

Vérifier : `java -version` et `mvn -v` doivent annoncer la version 21.

## 2. Build et tests

| Commande | Ce qu'elle fait |
|---|---|
| `mvn -q compile` | compile seulement le code du jeu |
| `mvn -q test` | tous les tests : unitaires, architecture (ArchUnit), golden master |
| `mvn -q test "-Dgroups=functional"` | seulement les parties jouées (tag `functional`) ; de même avec `integration` (Spring ou serveur démarré) et `architecture` (règles ArchUnit) |
| `mvn -q test "-DexcludedGroups=functional,integration,architecture"` | seulement les tests unitaires (ceux sans tag) |
| `mvn -q test -Dtest=DoorsTest` | une seule classe de test |
| `mvn -q test -Dtest=DoorsTest#nomDeLaMethode` | une seule méthode de test |
| `mvn clean verify` | build complet comme sur GitHub, avec le rapport de couverture `modules/ladybug-swing/target/site/jacoco-aggregate/index.html` (tous les modules) |
| `mvn -q package -DskipTests` | fabrique le jar `modules/ladybug-swing/target/ladybug-<version>.jar` sans relancer les tests |

`-q` (quiet) n'affiche que les erreurs. Pour garder une longue sortie sans encombrer l'écran :

| Poste | Commande |
|---|---|
| PC | `mvn clean verify *> build.log ; Get-Content build.log -Tail 40` |
| Mac | `mvn clean verify > build.log 2>&1 ; tail -40 build.log` |

## 3. Lancer le jeu

| Depuis | Commande |
|---|---|
| les sources | `mvn -q spring-boot:run` |
| le jar | `java -jar modules/ladybug-swing/target/ladybug-0.10.0-SNAPSHOT.jar` |
| le robot (`BotDemo`) | `mvn -q test-compile exec:java -Dexec.mainClass=com.kycox.game.testutil.BotDemo -Dexec.classpathScope=test` |

Rejouer la même partie dans le même style (graine et rendu imposés) :

```bash
java -Dladybug.seed=123 -Dladybug.rendering=LINES_RENDERING -jar modules/ladybug-swing/target/ladybug-0.10.0-SNAPSHOT.jar
```

Toutes les options (`-Dladybug.…`, dossier de lancement, fichiers externes) : [outils-et-options.md](outils-et-options.md).

## 4. Fabriquer un niveau

```bash
mvn -q compile
```

```bash
java -cp target/classes com.kycox.game.constant.level.generator.LevelGeneratorTool 42 17 levels
```

Arguments : graine, largeur (15, 17, 19 ou 21), dossier. Le fichier `generated-42.txt` se renomme en `level-N.txt` pour être joué.
Format d'un niveau : [format-niveau.md](format-niveau.md).

## 5. Qualité

| Outil | Commande | Rapport |
|---|---|---|
| Couverture (JaCoCo) | `mvn clean verify` | `modules/ladybug-swing/target/site/jacoco-aggregate/index.html` (tous les modules) |
| Tests de mutation (PIT), lents | `mvn test-compile org.pitest:pitest-maven:mutationCoverage` | `modules/<module>/target/pit-reports/index.html` (un rapport par module) |
| SonarQube Cloud | lancé par GitHub à chaque push (`build.yml`) | page du projet sur sonarcloud.io |
| Chiffres de santé | PC : `py .claude/skills/ladybug-modernisation/scripts/metrics.py` ; Mac : `python3 …` (même chemin) | dans le terminal |

Sur GitHub, PIT tourne avec `-Dpit.threads=2 -Dpit.timeoutFactor=2 -Djacoco.skip=true` (`mutation.yml`). Fiches des outils : [qualite/](qualite/).

## 6. Marathon du robot

Le robot joue des parties entières sur des niveaux inventés, pour vérifier qu'aucune ne se bloque.

### Sur le poste, en parallèle

| Poste | Commande |
|---|---|
| PC | `scripts\marathon-parallele.cmd 1 20 5 50` |
| Mac | `sh scripts/marathon-parallele.sh 1 20` |

Arguments, tous facultatifs : première partie, dernière partie, nombre de processus, niveaux par partie (par défaut 1, 20, puis 5 processus sur PC ou un par cœur moins un sur Mac, et 50).
Chaque lot écrit dans `marathon-<première partie>.log`. Le bilan :

| Poste | Commande |
|---|---|
| PC | `findstr /C:"MARATHON partie" marathon-*.log` |
| Mac | `grep "MARATHON partie" marathon-*.log` |

Une seule partie, sans le script : `mvn -q test -Djacoco.skip=true -Dtest=GeneratedMarathonTest -Dsurefire.failIfNoSpecifiedTests=false -Dmarathon.first=3 -Dmarathon.parties=1 -Dmarathon.levels=50`

### Sur GitHub (`marathon.yml`)

Il tourne seul **chaque nuit à 21 h UTC** (22 h à Paris en hiver), seulement si le build du même commit est vert. Ces commandes sont identiques sur PC et Mac :

| Commande | Ce qu'elle fait |
|---|---|
| `gh workflow run marathon.yml --ref develop` | le lance tout de suite (parties 1 à 20, 50 niveaux) |
| `gh workflow run marathon.yml -f first=1 -f last=5 -f levels=20` | le lance avec d'autres réglages |
| `gh run list --workflow marathon.yml --limit 5` | les derniers lancements, avec leur numéro |
| `gh run list --workflow marathon.yml --event schedule` | seulement les lancements de nuit |
| `gh run watch <numéro>` | suit un lancement en direct |
| `gh run view <numéro>` | le bilan : une ligne par partie |
| `gh run view <numéro> --web` | le même bilan dans le navigateur |
| `gh run download <numéro>` | récupère les logs (`marathon-*.log.gz`) |

## 7. Git et GitHub au quotidien

Une branche par étape, un commit par sous-étape, PR vers `develop` (voir `CLAUDE.md`). Identiques sur PC et Mac :

| Moment | Commande |
|---|---|
| Avant de commencer | `git switch develop` puis `git pull` |
| Nouvelle branche | `git switch -c etape-N-sujet` |
| Voir ce qui a changé | `git status` et `git diff` |
| Envoyer la branche | `git push -u origin etape-N-sujet` |
| Ouvrir la PR | `gh pr create --base develop` |
| État des vérifications de la PR | `gh pr checks` |
| Fusionner (merge commit) | `gh pr merge --merge` |
| Après la fusion | `git switch develop`, `git pull`, puis `git branch -d etape-N-sujet` |
| Derniers lancements de GitHub Actions | `gh run list --limit 10` |

## 8. Passer d'un poste à l'autre

En début de session, dans Claude Code : `/ladybug-arrivee`. À la fin : `/ladybug-cloture complete`.
Sans Claude Code, le script qui échange la mémoire et sauvegarde les sessions :

| Moment | PC | Mac |
|---|---|---|
| En arrivant | `powershell -ExecutionPolicy Bypass -File .claude\skills\ladybug-modernisation\scripts\sauvegarde-sessions.ps1 -Arrivee` | `sh .claude/skills/ladybug-modernisation/scripts/sauvegarde-sessions.sh --arrivee` |
| En partant | `powershell -ExecutionPolicy Bypass -File .claude\skills\ladybug-modernisation\scripts\sauvegarde-sessions.ps1` | `sh .claude/skills/ladybug-modernisation/scripts/sauvegarde-sessions.sh` |

Détails et premier démarrage d'un PC : [demarrage-windows.md](demarrage-windows.md).
