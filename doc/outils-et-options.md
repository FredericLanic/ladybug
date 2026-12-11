# Outils et options de Ladybug

Comment lancer le jeu avec des réglages précis, fabriquer des niveaux et lancer les tests.
Pour le format d'un fichier de niveau, voir [format-niveau.md](format-niveau.md).

## Java 21 obligatoire

Le projet se construit en **Java 21**. Avec un Java plus récent par défaut, Lombok casse la compilation :

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 21)
```

## Lancer le jeu

| Depuis | Commande |
|---|---|
| le jar | `java -jar modules/ladybug-swing/target/ladybug-0.10.0-SNAPSHOT.jar` |
| les sources | `mvn -q spring-boot:run` |

Le jeu cherche ses fichiers externes dans le **dossier de lancement** (le dossier courant) :

| Fichier ou dossier | Rôle |
|---|---|
| `levels/level-N.txt` | remplace (ou ajoute) le niveau N : il passe avant celui du jar |
| `config/application-context.xml` | remplace la configuration Spring des fantômes |
| `ladybug.properties` (ou `config/ladybug.properties`) | réglages d'apparence |
| `application.properties` | réglages de Spring Boot (format des logs, etc.) |

Depuis les sources, `-Dspring-boot.run.workingDirectory=<dossier>` choisit ce dossier de lancement. Exemple : la démo des portes, avec ses niveaux et sa configuration :

```bash
mvn -q spring-boot:run -Dspring-boot.run.workingDirectory=$HOME/Documents/perso/ladybug-demo-portes
```

## Options de lancement

| Option | Rôle |
|---|---|
| `--ladybug.config=file:…` | impose un fichier `application-context.xml` |
| `--ladybug.mode=LOCAL` | mode de lancement (seul mode pour l'instant) |
| `-Dladybug.seed=123` | rejoue le même hasard : la graine est écrite dans les logs à chaque partie (`Random seed …`) |
| `-Dladybug.rendering=LINES_RENDERING` | impose le style des murs au lieu du tirage au hasard : `LINES_RENDERING`, `TILES_RENDERING_492`, `TILES_RENDERING_584` ou `TILES_RENDERING_REDLINES` (une valeur inconnue revient au hasard) |
| `-Dladybug.startLevel=9` | la partie démarre au plus tôt à ce niveau (utile pour essayer les portes, à partir du 4, ou les niveaux inventés, à partir du 9) |
| `-Dladybug.litLamp=true` | impose le mode lampe à chaque niveau : `true` (allumée) ou `false` (éteinte). Sans l'option, tirage au hasard (F6 change ensuite en cours de niveau) |
| `-Dladybug.debug=true` | serveur web seulement : autorise l'envoi des zones cachées au mode debug du navigateur (touche `Entrée`). Coupé d'origine, à ne jamais activer en ligne |
| `-Dladybug.generator.secretDoors=2` | nombre de raccourcis secrets (portes) dans les niveaux inventés par le jeu ; 0 par défaut |
| `-Dladybug.generator.hiddenPockets=2` | nombre de cachettes (case cachée avec gomme et porte) dans les niveaux inventés ; 0 par défaut |

Les options `-D…` se placent **avant** `-jar` :

```bash
java -Dladybug.seed=123 -Dladybug.rendering=LINES_RENDERING -jar modules/ladybug-swing/target/ladybug-0.10.0-SNAPSHOT.jar
```

Depuis les sources, elles passent par `jvmArguments` :

```bash
mvn -q spring-boot:run -Dspring-boot.run.jvmArguments="-Dladybug.rendering=LINES_RENDERING -Dladybug.seed=123"
```

Une graine fixe et un rendu imposé permettent de rejouer exactement la même partie, dans le même style : pratique pour reproduire un bug ou faire une capture.

## Fabriquer un niveau

### À la main

Écrire `levels/level-N.txt` dans le dossier de lancement (format : [format-niveau.md](format-niveau.md)). Au démarrage, `LevelValidator` vérifie le niveau ; s'il n'est pas jouable, le jeu refuse de démarrer et liste toutes les erreurs, en français.

### Avec le générateur (`LevelGeneratorTool`, étape 7F-1)

```bash
mvn -q compile
```

```bash
java -cp target/classes com.kycox.game.constant.level.generator.LevelGeneratorTool 42 17 levels
```

| Argument | Rôle | Par défaut |
|---|---|---|
| graine | nombre entier : la même graine donne toujours le même niveau | obligatoire |
| largeur | 15, 17, 19 ou 21 cases (la hauteur est toujours 15) | 15 |
| dossier | où écrire le fichier | `levels` |

Les mêmes options `-Dladybug.generator.secretDoors=N` et `-Dladybug.generator.hiddenPockets=N` s'appliquent à l'outil (à placer avant `-cp`) : `java -Dladybug.generator.secretDoors=2 -Dladybug.generator.hiddenPockets=2 -cp target/classes … LevelGeneratorTool 42 17 levels`. Chaque tirage de porte ou de cachette est posé avec son symétrique.

Le fichier s'appelle `generated-<graine>.txt`. Le jeu ne charge que `level-1.txt`, `level-2.txt`, etc. : pour jouer un niveau généré, le renommer en `level-N.txt`.

Après le dernier niveau en fichier, le jeu invente lui-même les niveaux suivants avec ce générateur (étape 7F-3) : on ne tombe jamais à court de niveaux.

## Tests

| Commande | Ce qu'elle fait |
|---|---|
| `mvn -q test` | tous les tests : unitaires, architecture (ArchUnit), golden master |
| `mvn clean verify` | build complet, tests, et rapport de couverture JaCoCo dans `modules/ladybug-swing/target/site/jacoco-aggregate/index.html` (tous les modules) |
| `mvn -q test -Dtest=DoorsTest` | une seule classe de test |
| `mvn test-compile org.pitest:pitest-maven:mutationCoverage` | tests de mutation (PIT), lents, à la demande ; rapport dans `modules/<module>/target/pit-reports/index.html` (un rapport par module) |

Le **golden master** (`GoldenMasterGameTest`) rejoue une partie à graine fixe et compare son déroulé à une référence enregistrée : il détecte tout changement de comportement du jeu.

### Voir jouer le robot (`BotDemo`)

Le vrai jeu, avec sa fenêtre, où Ladybug est jouée par un robot (fuir, chasser, manger). Il est rangé dans les tests : il n'entre jamais dans le jar livré.

```bash
mvn -q test-compile exec:java -Dexec.mainClass=com.kycox.game.testutil.BotDemo -Dexec.classpathScope=test
```

La démo lance une partie toute seule après environ 4 secondes, et recommence à chaque fin de partie. Touche 2 pendant la présentation : jouer le fantôme humain (ZQSD) contre le robot. Échap : quitter.
