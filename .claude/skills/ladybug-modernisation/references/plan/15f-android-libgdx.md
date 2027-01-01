# C'hoari Ladybug : application Android et dessin libGDX commun (I17b et I18)

Plan rédigé le 30/12/2026 après un essai jetable réussi sur le téléphone de Frédéric. Remplace I17b, I17c et I18 de `15-etape-10.md`. Passe avant Spring Boot 4 et avant I27 (Frédéric, 30/12/2026).

**But** : une vraie application Android, publiée sur le Play Store, et comprendre la publication. **Première échéance** : démo jouable à l'apérOX du **mardi 16 février 2027**, soit 7 semaines après la rédaction du plan.

## Ce que j'ai trouvé

**L'essai jetable** (dossier `ladybug-essai-android`, hors du dépôt, Galaxy A06, Android 16, écran 720 × 1600)

| Question | Réponse mesurée |
|---|---|
| Le cœur en Java 21 tourne-t-il sur Android ? | Oui, sans modifier une ligne |
| Fluidité | 60 images par seconde, aucune en retard après le démarrage |
| Un battement | 4 à 10 ms au pire en jeu, pour 40 disponibles |
| Démarrage | un gel d'environ 1,4 s, à cacher derrière l'intro |
| Taille | 14 Mo en version de mise au point |
| Commande au doigt | glisser **et** croix : Frédéric veut les deux, au choix dans les réglages |

**Ce qui est prêt**
- Le labyrinthe fait 15 × 48 = 720 pixels : exactement la largeur du A06.
- Les vues ne lisent que le `GameSnapshot` ; `GameLoop` n'a besoin que d'être réveillée.
- `ladybug-desktop` contient déjà de la logique d'affichage sans Swing : menu, `RayCaster`, `MazeOutline`, `WallSpot`, `ClickZones`.
- La page web fait déjà le même travail : scène calculée à part, glissement entre deux battements (`scene.ts`, `motion.ts`, `animation.ts`).

**Ce qui manque ou gêne**
1. `ladybug-desktop` dépend de Spring, de `javax.sound` et de Jamepad : le découpage du 09/12 (libGDX dépend de desktop) ne marcherait pas sur Android.
2. Le jeu n'est assemblé que par Spring (`CoreBeansConfiguration` et le XML). `GameModel.init()` est privé, appelé par réflexion.
3. `MazeOutline` porte `@GuiComponent` (Spring) sans en avoir besoin pour son calcul.
4. La table des murs existe en deux exemplaires (`LinesRendering`, `walls.ts`). Un troisième serait de trop.
5. Les images font 46 × 46 : nettes sur le A06, un peu floues sur un écran plus fin.
6. `menu_music.wav` dépasse 1 Mo non compressé : libGDX demande `Music` et non `Sound`. Les 16 autres sons passent.
7. `java.net.http` n'existe pas sur Android : le jeu en ligne demandera un autre transport derrière `GameTransport`.
8. Droits (`doc/images.md`) : police du bureau, décors `584` et `redLines` non réglés ; habillage OXiane à ne pas publier sans nouvel accord. **Changé le 31/12/2026** (voir A4) : Frédéric veut l'habillage OXiane et les quatre styles de murs dans le jeu Android, et verra les droits avant le Play Store.

## Décisions (Frédéric, 30/12/2026)
- Nom : **C'hoari Ladybug** ; gratuit, sans publicité, sans collecte de données.
- Première version : **solo, sans connexion** ; le jeu en ligne vient ensuite.
- Contenu : 30 niveaux, pause automatique, reprise au niveau, sons et bouton muet, vibration, français et anglais, intro, crédits, lampe avec un voile plus clair.
- Tous les modules restent. Swing garde l'histoire du projet.
- Style de la page web pour la démo ; style plus travaillé avant la publication.
- Commande : la croix (le glissement, prévu au départ, est supprimé depuis le 01/01/2027).

**Proposé, à confirmer à la relecture**
- Glisser par défaut ; écran vertical ; reprise au **début** du niveau ; Android 10 (API 29) au minimum.
- Swing : corrigé et jouable, sans recevoir toutes les nouveautés. libGDX est exempté de « toutes les versions » jusqu'à P1.
- Pas de libGDX pour le web : la page TypeScript reste la version web.
- Identifiant `com.kycox.choariladybug`, **définitif** après le premier envoi.

## Les modules

| Module | Rôle | Dépend de | Spring |
|---|---|---|---|
| `ladybug-presentation` (nouveau) | logique d'affichage commune, sans dessin | cœur | non |
| `ladybug-libgdx` (nouveau) | dessin, commandes et sons libGDX, communs à toutes les cibles | presentation, `gdx` | non |
| `ladybug-libgdx-desktop` (nouveau) | fenêtre Windows et Mac (LWJGL3) | libgdx | non |
| `android/` (nouveau, **Gradle**) | l'application : cycle de vie, icône, signature | libgdx | non |
| `ladybug-desktop`, `ladybug-swing` | inchangés dans leur rôle | presentation | oui |

- Même dépôt. `mvn install` met les jars dans le dépôt Maven local, Gradle les y lit (`mavenLocal()` limité au groupe `com.kycox`). `~/.m2/settings.xml` n'est pas touché.
- Le lanceur PC libGDX n'a pas besoin de Spring : écart avec le cadrage du 09/12, qui prévoyait le contexte Spring.
- Versions vérifiées le 30/12/2026 : libGDX 1.14.2 (dernière sur Maven Central), plugin Android 9.5.3, Gradle 9.9.4 (9.6 au minimum), API cible 36, JDK 21.

## Règles communes à toutes les sous-étapes
- Une branche et une PR par sous-étape, un commit par changement ; Clean Code puis boy-scout (`[Nettoyage]` à part, en-têtes GPL 2026) ; tests écrits avec le code ; `verify` ciblé puis `couverture-branche` ; contrôle d'écart.
- **Calculer et dessiner sont séparés** : la scène, le glissement, les poses et les gestes sont des classes sans libGDX, testées à 80 %. Le dessin reste mince et se vérifie à l'œil sur PC et sur le téléphone.
- Le cœur ne connaît ni libGDX ni Android : `com.badlogic..` et `android..` s'ajoutent aux règles de `CoreIndependenceTest`.
- Golden masters inchangés. Aucun secret dans le dépôt (clé de signature, mots de passe).

## Tranche A : la démo de l'apérOX

### A1 — `ladybug-presentation` : sortir la logique commune (aucun changement de comportement)
- **Fichiers** : nouveau module et son pom ; `git mv` depuis `ladybug-desktop` de `MazeOutline`, `OutlineBlock`, `WallSpot`, `FpsCamera`, `RayCaster` et leurs tests ; pom racine (modules, rapports lus par Sonar), `ARCHITECTURE.md`.
- **Refactoring** : « Move Class » ; `MazeOutline` perd `@GuiComponent`, son bean passe dans une configuration du bureau. Puis « Extract Class » : la table des murs quitte `LinesRendering` pour `WallStrokes` (liste de traits, sans AWT), que Swing dessine.
- **Filet** : `LinesRenderingGoldenTest`, `WallSpotTest`, `MazeOutlineTest`, sans les modifier.
- **Tests ajoutés** : `WallStrokes` rend les mêmes traits que `walls.ts` sur un petit labyrinthe ; `PresentationArchitectureTest` (ni Spring, ni AWT, ni Swing, ni libGDX).
- **Clean Code** : un trait est un objet nommé (droite ou arc), pas une série de nombres ; une seule table de règles en Java.
- **Clean Architecture** : presentation → cœur. Les paquets répartis sur deux modules sont renommés en `com.kycox.game.presentation`. Le menu (`DesktopMenu`…) reste dans desktop jusqu'à P1 : à signaler, pas à déplacer en douce.

### A2 — le jeu assemblé sans Spring
- **Fichiers** : cœur : `GameAssembly` (nouveau, paquet `com.kycox.game.assembly`), `GameModel.init()` rendu public ; `ladybug-spring` : test de comparaison.
- **Contenu** : `GameAssembly` crée une partie avec les réglages du jeu (fantômes, vitesses, portes, niveaux) ; l'appelant donne le dossier de sauvegarde, les textes et le destinataire des photos.
- **Tests** : la partie assemblée à la main et celle de Spring donnent **les mêmes photos** avec la même graine, sur plusieurs milliers de battements ; niveau sauvegardé absent ou illisible.
- **Clean Code** : une petite méthode par groupe d'objets (fantômes, états, portes) ; paramètres regroupés dans un objet.
- **Clean Architecture** : l'assemblage est le bord du cœur, aucune classe du jeu ne le connaît. **Écart à signaler** : les réglages des fantômes existent alors en XML (PC, décision C01) et en Java (Android) ; le test de comparaison empêche qu'ils divergent.

### A3 — `ladybug-libgdx` : voir le jeu sur PC
- **Fichiers** : `ladybug-libgdx` : `SceneBuilder`, `Motion`, `Poses` (sans libGDX), `ScenePainter`, `Images`, `LadybugGame` ; `ladybug-libgdx-desktop` : `DesktopLauncher` ; `lancer-libgdx.ps1` et `lancer-libgdx.sh`.
- **Contenu** : murs dessinés une fois par niveau dans une image, gommes, fruits, téléporteurs, portes, Ladybug et fantômes, bandeau (niveau, score, vies), glissement à 60 images par seconde ; flèches du clavier.
- **Tests** : ordre des calques (la gomme sur une téléportation reste visible, comme corrigé sur le web) ; glissement et saut net ; bouche et agonie (seulement `upFull`, `up1`, `up2` en marche : erreur faite dans l'essai) ; fantôme gris ; zone cachée déguisée.
- **Clean Code** : portage de `scene.ts`, `motion.ts` et `animation.ts` en classes courtes ; aucune heure lue dans les calculs, elle est donnée.
- **Clean Architecture** : `ScenePainter` seul connaît libGDX ; `LibgdxArchitectureTest` interdit Spring, AWT, Swing, LWJGL3 et Android dans le module commun.
- **À essayer sur Mac** : le journal de libGDX dit que `-XstartOnFirstThread` n'est plus nécessaire depuis la 1.11, son guide le demande encore.

**Découpage et écarts décidés avec Frédéric (30/12/2026)**, en deux PR :
- PR 1 (faite) : A3a, textes dans `ladybug-core` (lisibles sans Spring) ; A3b, `HiddenZoneView` dans presentation (le serveur s'en sert) et heure prévue du battement (`GameLoop.lastBeatDueNanos`) ; A3c, module `ladybug-libgdx` avec `BundleMessages`.
- PR 2 : A3d, `Motion` et `Poses` ; A3e, `SceneBuilder`, `Scene`, `DoorFaces`, `GameSession` (paquet `libgdx.scene`, sans `com.badlogic`), clés de textes `hud.*` en casse normale ; A3f, `ScenePainter`, `Brush`, `Images`, `LadybugGame`, module `ladybug-libgdx-desktop`, lanceurs ; A3g, clôture.
- Images Ladybug **avec le logo OX**, reprises de la page web. À revoir avant le Play Store.
- Aucune exception à la couverture : le dessin se teste avec de faux objets libGDX.
- Lampe non dessinée avant P2 ; police par défaut de libGDX ; sauvegarde dans `~/.choari-ladybug` ; un seul jar (`maven-shade-plugin`).

**Écarts constatés à la fin de la PR 2 (31/12/2026)**, à confirmer par Frédéric :
- Les murs sont **redessinés à chaque image**, sans `FrameBuffer` : leurs traits ne sont recalculés que si le labyrinthe ou les cases révélées changent. À mesurer sur le A06 en A4 ; l'image en cache reste possible.
- La première partie ne démarre pas à la création de `GameSession` mais **quand le jeu est prêt** (écran de présentation) : sinon les vies ne sont pas préparées.
- `GdxCanvas`, `Images`, `ArrowKeys` et `LadybugGame` connaissent aussi libGDX, pas seulement `ScenePainter` : la règle tenue est « `libgdx.scene` sans libGDX ».
- Flèches essayées au clavier sur PC (gauche, haut, droite ; Échap). Mac non essayé.

### A4 — jouable au doigt sur le téléphone
- **Fichiers** : `ladybug-libgdx` : `SwipeGesture`, `DirectionCross`, `TouchInput` ; `android/` : projet Gradle avec son lanceur (`gradlew`), `AndroidLauncher`, manifeste ; `installer-android.ps1` et `installer-android.sh` ; `.gitignore` (sorties Gradle, `local.properties`, `*.jks`, `*.keystore`) ; `InputSource.TOUCH` dans le cœur.
- **Contenu** : glisser ou croix, bascule provisoire à l'écran ; labyrinthe sous l'encoche (43 pixels sur le A06) ; pause au retour, à l'appel et à la mise en veille ; on reprend en touchant l'écran ; écran gardé allumé pendant la partie seulement.
- **Tests** : seuil du geste, deux virages sans lever le doigt, diagonale (l'axe le plus poussé gagne, comme la manette), deuxième doigt ignoré, toucher simple, bords de la croix ; pause puis reprise sans rattraper le temps perdu ; `PlayerInputs` avec `TOUCH`.
- **Clean Code** : le seuil du geste est une constante nommée ; une classe par commande derrière une même interface, sans booléen.
- **Clean Architecture** : `android/` ne contient que le lanceur ; toute la logique est testée côté Maven.

**Découpage et ordre décidés avec Frédéric (31/12/2026)** : le projet Android avant le doigt, pour voir le jeu sur le téléphone au plus tôt.

- **A4c, le projet `android/`** (faite) : un seul module Gradle à la racine d'`android/`, versions du jeu et de libGDX lues dans le `pom.xml` racine, jars lus dans le dépôt Maven local, `installer-android.ps1` et `.sh`. Dans `ladybug-libgdx` : le jeu calé sous l'encoche (`Screen`, `TopViewport`) et l'interface `ScreenKeeper`.
- **A4a, les commandes au doigt** : `SwipeGesture`, `DirectionCross` (sans libGDX), `TouchInput`, interface `DirectionControl` suivie aussi par `ArrowKeys`, `InputSource.TOUCH`, bouton provisoire « glisser / croix ».
- **A4b, pause et reprise** : `GameSession.pause()` et `resume()`, texte `hud.pause`, reprise en touchant l'écran ou par Entrée.

**Écarts d'A4a et A4b (31/12/2026)**
- La pause du cœur (`GameModel.pauseGame`) ne fige que le jeu en cours, pas le décompte ni l'agonie : la pause libGDX arrête l'horloge de `GameSession`. Le cœur ne change pas.
- Pas d'interface commune `DirectionControl` : les flèches se lisent à chaque image, le doigt arrive par événements (`TouchInput`).
- La vue descend jusqu'au bas de l'écran pour dessiner les commandes ; sur PC, agrandir la fenêtre en hauteur pour les voir.
- Partie finie, un toucher en relance une (sans lui le téléphone restait bloqué) ; la touche Retour met en pause, puis quitte.

- **A4d** (faite le 31/12/2026) : essai sur le A06 et mesures.
  - **Avant** : environ 40 images par seconde en régime établi ; dessin 21 à 24 ms, dont 16 à 17 ms de murs ; battement 1 à 2 ms.
  - **Après le cache des murs** (`WallsCache`, image de fond `FrameBuffer`) : 60 images par seconde ; dessin 10 ms en moyenne, 14 ms pour 95 % des images (version de débogage).
  - **Écart avec A3** : les murs ne sont plus redessinés à chaque image.
  - **Changé par Frédéric (31/12/2026)** : la croix est la commande par défaut, à la place du glissement ; sans place sous le jeu, le glissement reste seul.
  - **Plantage corrigé** : lancé écran éteint, `pause()` arrivait avant `create()`.
  - **Vérifié** : murs à l’endroit, retour depuis l’accueil (pause, même partie).
  - **À reconfirmer** : veille et réveil, touche Retour, mode sombre, pause pendant le décompte et l’agonie, partie finie puis relancée.
- **A4 bis, les styles de murs** (après A5) : la règle du nom de tuile monte dans presentation (`WallTile`), les trois `TilesRendering…` s'en servent (« Replace Conditional with Calculation », golden master inchangé), libGDX pose traits ou tuiles selon le style de la photo.

**Constaté en A4c**
- Les jars Maven marchent tels quels sur Android : images et textes lus dans le classpath, `GameAssembly`, `switch` sur les types.
- Gradle lit le `pom.xml` des jars et remonte jusqu'au parent Spring Boot : ces fichiers se téléchargent une fois.
- Seules les bibliothèques `arm64-v8a` sont embarquées ; le 32 bits (`armeabi-v7a`) est à décider en P4.
- Le A06 est sous Android 16 : Android 10 reste à essayer (P4, émulateur), certaines API Java récentes (`String.formatted`) pouvant y manquer.
- Règle pendant le développement Android (31/12) : le code commun peut être modifié, mais aucune nouvelle fonctionnalité pour le web ni le bureau.

### A5 — les finitions de la démo
- **Fichiers** : `ladybug-libgdx` : `GameAudio`, `Vibration` (interface) ; `android/` : icône, nom ; CI : `.github/workflows/android.yml` (construit l'application à chaque PR qui touche au code, `permissions: contents: read`, sans clé).
- **Contenu** : sons du jeu (`Music` pour la musique du menu, `Sound` pour le reste), bouton muet mémorisé, vibration à la perte d'une vie, fin de partie et « Rejouer », préparation cachée derrière le logo.
- **Tests** : quel son pour quelle photo, muet, sirènes ; choix du lecteur selon le son.
- **Clean Code** : `GameSounds` (bureau) et `sounds.ts` comparés d'abord ; la règle commune monte dans presentation si elle est la même.
- **Clean Architecture** : sons et vibration derrière une interface, le jeu tourne sans eux.

**Découpage d'A5 (31/12/2026)**, en trois PR : A5a (`SoundRules` dans presentation), A5b (sons), A5c (bouton muet) ; A5d (vibration), A5e (icône et démarrage) ; A5f (CI), A5g (essai sur le A06).

**Faits et écarts d'A5a à A5c**
- Android ne lit pas un son dans un jar : `android/build.gradle` recopie les `.wav` du cœur dans les `assets` (`syncSounds`) ; ils restent aussi dans le jar, où le cœur lit leur durée.
- `Music` pour les trois musiques (menu, début de niveau, entracte), pas seulement celle du menu.
- libGDX ne dit pas si un son joue encore : `GameAudio` déduit sa fin de sa durée.
- Le bouton muet est à côté de celui des commandes ; sur PC, il demande une fenêtre agrandie en hauteur.

**Faits et écarts d'A5d et A5e**
- Vibration de 200 ms à chaque vie perdue, même son coupé.
- Le « fantôme OXiane » est le logo OX (un O au-dessus d'un X) : icône redessinée en vectoriel, blanche sur bleu nuit. Droits à régler avant le Play Store.
- Écran de démarrage aux mêmes couleurs ; le gel d'environ 1,4 s n'est pas remesuré (à faire en A5g).

**Essai d’A5g et retouches (01/01/2027, PR des textes et commandes)**
- Essais à la main réussis : icône, vibration (son allumé et coupé), pause au décompte et à l’agonie, partie finie puis relancée. Restent : veille, retour à l’accueil, touche Retour, mode sombre, muet conservé, mesure du démarrage.
- Textes : police Droid Sans Bold (dessinée par `doc/police/GeneratePolice.java`), blancs avec ombre ; départ à 10 % de la hauteur du labyrinthe (15 % comme le web jugé trop grand), annonces à 6 %.
- Commandes : croix seule ; glissement et bouton de choix supprimés ; icônes pause à gauche et son à droite. Sans place sous le jeu (tablette), plus de commande au doigt : à traiter en P4.
- La première partie attend un toucher ou Entrée (`hud.start`).
- **Changement de plan** : l’intro C’hoari Kylo passe de P1 à A5 (logo au lancement, puis animation comme le web).

**Clôture d'A5g (01/01/2027)**
- Intro C'hoari Kylo faite (PR #385) : calcul commun au bureau et à Android dans `ladybug-presentation`, sans AWT ; dessin libGDX par pochoir ; un toucher ou une touche la passe.
- Vérifié par USB sur le A06 : son coupé conservé après fermeture ; retour à l'accueil, veille et touche Retour mettent en pause sans perdre la partie ; un second Retour quitte, et la relance marche ; lancement en mode clair, puis retour au mode sombre sur l'accueil.
- Démarrage à froid, cinq essais avec `am start -W` : 0,96 à 1,46 s jusqu'au premier affichage. La préparation cachée derrière l'intro n'est pas mesurée à part.
- Restent : bascule clair/sombre en pleine partie, Android 10 (P4).

**A5f (01/01/2027)** : `android.yml` construit l'application sur Linux ; il se déclenche quand changent `android/`, le cœur, presentation, libgdx ou les fichiers Maven, et n'est pas exigé pour fusionner.

**Icône refaite (01/01/2027)** : le logo OX seul ne convenait pas à Frédéric. L'icône montre Ladybug en bleu entourée des quatre fantômes pastel à bandana (`res/drawable/app_icon.xml`). Avant le Play Store : elle ressemble de près à un jeu d'arcade connu, risque de refus à vérifier, avec les droits sur le logo OX.

### A6 — répétition
- Partie complète sur le A06, à la croix ; projection par câble avec `scrcpy` ; secours : version libGDX PC et vidéo enregistrée la veille.
- Installation par le public depuis le test interne **si le compte est prêt** ; la démo n'en dépend pas.

**Ordre** : A1 → A2 → A3 → A4 → A5 → A6. A2 ne dépend pas de A1. **Si le temps manque**, on coupe dans A5 (vibration, puis CI), jamais dans les tests.

## Tranche P : l'application publiée (à détailler après la démo)
- **P1, menus** : accueil, réglages (son, langue), crédits, textes anglais et français. La logique de `DesktopMenu` monte alors dans presentation.
- **P2, jeu complet** : lampe avec voile plus clair, messages, vie gagnée, victoire, reprise au niveau après fermeture par Android.
- **P3, apparence** : style travaillé, images plus grandes (dessins d'origine Gimp), police à revoir (Droid Sans Bold depuis A5g), à noter dans `doc/images.md`.
- **P4, autres appareils** : Android 10 dans l'émulateur, écrans plus fins et plus courts, tablettes, coupures.
- **Ensuite** : jeu en ligne, première personne (I27), manette, habillages, scores.

## Publication sur Google Play

Règles lues sur les pages officielles de Google le 30/12/2026, à relire avant chaque envoi.

| Étape | Qui | Détail |
|---|---|---|
| 1. Compte développeur | Frédéric | 25 $ une fois ; pièce d'identité ; vérification depuis un vrai téléphone Android 10 ou plus. À lancer en janvier |
| 2. Clé d'envoi | Frédéric | créée et gardée hors du dépôt, avec une copie. Perdue, elle se remplace ; Google garde la clé définitive |
| 3. Paquet signé (AAB) | Claude prépare, Frédéric signe | API cible 36 obligatoire pour une nouvelle application depuis le 31/08/2026 |
| 4. Test interne | ensemble | jusqu'à 100 testeurs, sans condition préalable. C'est là qu'on apprend le mécanisme |
| 5. Fiche | ensemble | nom (30 caractères au plus), description courte (80), icône 512 × 512, bandeau 1024 × 500, au moins 2 captures |
| 6. Déclarations | Frédéric valide | données collectées : aucune, mais formulaire **et** politique de confidentialité obligatoires ; classification par âge ; public visé |
| 7. Test fermé | Frédéric recrute | au moins **12 testeurs inscrits pendant 14 jours de suite** |
| 8. Accès à la production | Frédéric | demande à Google, réponse en général en 7 jours ou moins |

- **Pages mémoire de 16 Ko** : exigées par Google ; `libgdx.so` 1.14.2 est bien aligné (vérifié, `0x4000`).
- **Public visé** : cocher « enfants » ajoute des règles. Recommandation : 13 ans et plus, à confirmer par Frédéric.
- **Nom** : vérifier sur le Play Store qu'il est libre avant l'étape 5.
- Le jeu étant sous GPL v3, la fiche et les crédits donnent l'adresse du code source.

## Points à décider

| Sujet | Recommandation |
|---|---|
| Répétition (A6) | terminée le 9 février, une semaine avant |
| Public visé | 13 ans et plus |
| Android minimum | 10 (API 29) |
| Politique de confidentialité | une page du dépôt GitHub |
| Citer Jim Etevenard et `1iRyC` dans les crédits | oui, avec leur accord sur le nom affiché |

## Vérification
- À chaque PR : tests, Sonar, golden masters. À partir de A3 : essai sur PC. À partir de A4 : essai sur le A06, avec les mesures de fluidité au journal.
- Fin de tranche A : partie complète au doigt à 60 images par seconde, pause et reprise, bureau Swing et page web inchangés.
