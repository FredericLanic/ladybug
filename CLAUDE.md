# Ladybug : règles pour Claude

Jeu de labyrinthe en Java 21 / Swing / Spring Boot (`com.kycox.game`), en cours de modernisation.
Le skill `ladybug-modernisation` donne l'état du chantier et où trouver le détail.

## Qualité du code : toujours, sans attendre qu'on le demande
**Clean Code**, **Clean Architecture** (Robert C. Martin) et le **boy-scout** s'appliquent à chaque instant, à **toutes les étapes et sous-étapes**, y compris les corrections et les petites modifications (Frédéric, 19/12/2026). Chaque liste de tâches qui touche au code contient ces passages avant « montrer le diff ». Détail ci-dessous.

## Règles de travail
- **Discuter avant d'agir** : aucune branche, build, modification ou commit sans un feu vert explicite (« vas-y »). La lecture reste permise.
- Une branche par étape (`etape-N-sujet`, depuis `develop` à jour), un commit par sous-étape, diff montré avant chaque commit, PR vers `develop` en merge commit.
- **Sonar à chaque PR** : toute classe modifiée (même un simple import) doit être couverte à 80 % au moins. Une classe déplacée ou renommée compte comme du nouveau code, et ce nouveau code doit être couvert à 80 %, `catch` et cas d'erreur compris. En écrivant le code, prévoir un test par branche d'erreur (`catch`, `null`, fichier absent), quitte à rendre une dépendance injectable. **Tests en local : Claude choisit lesquels lancer selon les fichiers modifiés** (Frédéric, 13/12/2026 ; quelques tests ciblés pour une petite modification, tout un module ou `mvn clean verify` pour un changement large ; la suite complète tourne sur GitHub à l'ouverture de la PR). Avant chaque push : un `verify` qui couvre les classes touchées, puis le script `couverture-branche` (`.ps1` sur PC, `.sh` sur Mac, dans les scripts du skill `ladybug-modernisation`) ; une classe signalée reçoit ses tests avant de pousser. Ne pas attendre Sonar après le push. Exception : si la branche ne touche que de la documentation (`.claude/`, `doc/`, fichiers `.md`), pousser sans build ni script de couverture.
- **Sonar, le reste de la barrière** : sur le nouveau code, fiabilité, sécurité et maintenabilité notées **A** (une seule remarque peut faire échouer la PR), moins de 3 % de lignes dupliquées, tous les points sensibles (« hotspots ») revus. En écrivant le code, éviter les défauts connus, par exemple créer un `Random` ou un `SecureRandom` à chaque appel (règle `java:S2119` : le garder dans un champ réutilisé). Une PR refusée se lit sans compte sur `https://sonarcloud.io/api/issues/search?componentKeys=FredericLanic_ladybug&pullRequest=<n>&resolved=false`.
- **Méthode du boy-scout, automatique** : à chaque tâche qui modifie du code, sans attendre qu'on le demande, faire ce passage avant de montrer le diff et dire dans le récapitulatif ce qui a été nettoyé (ou « rien à nettoyer »). Elle consiste à laisser les fichiers touchés plus propres qu'on ne les a trouvés (renommage obscur, code mort, Javadoc manquante), en petits commits `[Nettoyage]` séparés des changements de jeu, sans changement de comportement, limités aux fichiers de la tâche, y compris le code autour des modifications (imports mal rangés, Javadoc coupée ou désalignée, commentaire orphelin). Les gros chantiers sont signalés, pas faits en douce.
- **Clean Code, obligatoire à chaque modification de code** (Frédéric, 19/12/2026) : appliquer les principes de *Clean Code* de Robert C. Martin au code écrit et au code autour :
  - des noms qui disent l'intention ;
  - de petites fonctions qui font une seule chose, à un seul niveau d'abstraction ;
  - peu d'arguments, sans booléen qui change le comportement ;
  - pas de doublons ;
  - pas d'effet caché ;
  - une gestion d'erreur claire (exceptions plutôt que `null` ou codes de retour) ;
  - un commentaire seulement quand le code ne peut pas le dire ;
  - du code mort supprimé, pas commenté.

  Ce passage se fait avant le boy-scout, toujours avant de montrer le diff, et le récapitulatif dit ce qui a été appliqué. Une refonte qui dépasse les fichiers de la tâche est signalée, pas faite en douce.
- **Clean Architecture, obligatoire** (Frédéric, 19/12/2026) : appliquer les règles de *Clean Architecture* de Robert C. Martin à tout code ajouté ou déplacé.
  - **Les dépendances pointent vers le cœur.** `ladybug-core` (les règles du jeu) ne connaît ni Spring, ni Swing, ni le réseau, ni le protocole. `CoreIndependenceTest` le vérifie ; ne jamais l'assouplir.
  - **Les détails dépendent du cœur.** Les écrans, le serveur, le WebSocket et les sons dépendent du cœur, et le cœur passe par des interfaces qu'ils implémentent.
  - **Un module ou un paquet a une seule raison de changer** (principes SOLID).
  - **Aucune boucle entre paquets** (règle ArchUnit).
  - **Les frameworks restent aux bords.** L'assemblage Spring vit dans `ladybug-spring`, en XML.

  Quand un changement irait contre ces règles, je le dis avant de coder. Les écarts déjà présents dans le code sont signalés pour un chantier à part, pas corrigés en douce. Voir `ARCHITECTURE.md`.
- **Refactoring à la Fowler** (*Refactoring*, Martin Fowler) : changer la structure sans changer le comportement, par petits pas, tests verts après chaque pas. Nommer dans le plan la transformation appliquée (« Extract Function », « Replace Conditional with Polymorphism »…). Avant de refactorer du code mal couvert, poser d'abord un filet (test ou golden master). Un refactoring et un changement de comportement ne vont jamais dans le même commit.
- **Toutes les versions** (Frédéric, 29/12/2026) : une amélioration du jeu se fait pour le bureau et le web, et bientôt Android ; le plan prévoit une sous-étape par version.
- **Tests écrits avec le code** : chaque comportement ajouté ou corrigé a son test dans le même commit. Pour un bug, le test est écrit d'abord et vu en échec. Un test vérifie un résultat observable, pas seulement que la ligne a été exécutée.
- **Tests de mutation (PIT)** : ils tournent chaque nuit sur `develop` (`mutation.yml`, seuil 60 %, environ 20 min) ; les écrans Swing (`engine.view`) en sont exclus. Quand une étape change des règles du jeu, lire le rapport après la fusion et ajouter les tests qui manquent aux classes touchées. En local, seulement sur demande.
- **En-tête de copyright** : tout fichier de code créé ou touché (Java, TypeScript, XML) porte l'en-tête GPL v3 « Copyright (C) 2026  Frédéric Lanic », avec le même texte que `modules/ladybug-core/src/main/java/com/kycox/game/body/Body.java`, année 2026 (en XML, dans un commentaire après la ligne `<?xml …?>`). L'ajout va dans le commit `[Nettoyage]`.
- **Plans détaillés** (demandé par Frédéric, 15/12/2026) : un plan se présente en sous-étapes (4a, 4b…), chacune avec les fichiers touchés, les tests, son passage Clean Code (ce qui sera appliqué concrètement : noms, découpage, doublons, effets cachés, commentaires), son contrôle Clean Architecture (sens des dépendances, nouvelles dépendances, écarts à signaler), les points à décider avec ma recommandation, puis l'ordre et la vérification. Ce qui est trouvé dans le code vient d'abord (« ce que j'ai trouvé »). Un plan sans ces deux passages est incomplet (Frédéric, 19/12/2026).
- **Contrôle d'écart** : en fin de tâche de code, comparer le résultat au fichier d'étape du plan (`references/plan/` du skill `ladybug-modernisation`). Signaler tout écart et demander à Frédéric s'il faut corriger le code ou changer le plan.
- **Leçons** : une leçon apprise en travaillant (piège, erreur à ne pas refaire) part dans la même PR que le code, pour que Mac et PC aient les mêmes. La noter dans `references/decisions.md` du même skill ; dans ce fichier seulement si elle vaut à chaque session.
- Répondre **en français**, vocabulaire accessible. Code en anglais, commentaires et Javadoc en français.
- Ne jamais toucher à `~/.m2/settings.xml` ni lire les clés privées.

## Économie de tokens (demandé par Frédéric)
- Ne lire que ce qui sert à la tâche : utiliser `grep`/`Glob` et lire des **extraits** (offset/limit), pas des fichiers entiers.
- Plan : lire seulement `.claude/skills/ladybug-modernisation/references/plan/<étape en cours>.md`.
- Journal : ne jamais le relire en entier ; chercher avec `grep -rn "mot" .claude/skills/ladybug-modernisation/references/journal/`.
- Ajouter au journal **sans le lire** : `cat >> .claude/skills/ladybug-modernisation/references/journal/AAAA-MM-JJ.md <<'EOF' … EOF`, quelques lignes seulement.
- Commandes bavardes : `mvn -q …` ; rediriger les longues sorties dans un fichier (`> /tmp/sortie.log 2>&1`) et n'en lire que la fin (`tail -40`).
- Dashboard, pages et sauvegardes : **seulement** à `/ladybug-cloture complete` (le skill liste tous les documents). La clôture légère se limite au journal, à `decisions.md`, aux synthèses et à la ligne « État ». PDF et aperOX : seulement sur demande.
- Graphify et Context7 : seulement sur demande, ou Context7 avant une montée de version.

## Choix du modèle (règle de Frédéric, 26/11/2026)
Toujours le modèle **le moins cher qui fait bien la tâche** :
- **Haiku** : déléguer aux sous-agents `explorateur` et `verificateur` (`.claude/agents/`) **seulement si la tâche produirait une longue sortie** (build complet, robot, exploration de plusieurs packages). Une recherche de 1 ou 2 `grep` ou un test ciblé se fait directement : un sous-agent démarre à vide et coûterait plus cher.
- Ne jamais changer de modèle ni déléguer « pour voir » : chaque changement doit économiser des tokens.
- **Sonnet** (modèle par défaut du projet) : refactoring, écriture de code et de tests, fiches de patterns, clôture.
- **Opus** : seulement pour une conception difficile (architecture du réseau, perception, labyrinthe dynamique) ou un bug que Sonnet n'a pas résolu. Dans ce cas, proposer à Frédéric `/model opus` en une phrase, puis revenir à `/model sonnet` une fois la décision prise.

## Conversations (Mac et PC)
- Sessions et mémoire sont locales à chaque poste ; elles passent par le dépôt **privé** `FredericLanic/ladybug-memoire-privee`, cloné à côté de `ladybug` (jamais de sessions brutes dans ce dépôt public).
- Début de session : `/ladybug-arrivee` ; sauvegarde : `/ladybug-cloture complete` (détail dans ces deux skills, nouveau poste : `doc/demarrage-windows.md`).

## Build
- Ladybug reste en **Java 21** (migration en Java 25 plus tard, Frédéric, 20/12/2026). `maven-toolchains-plugin` compile et teste avec un JDK 21, même si Maven tourne avec un JDK plus récent.
- Si le Java par défaut du poste est plus récent : définir `JAVA21_HOME` vers le JDK 21 (Windows et Mac). Sans cela, la construction s’arrête avec « Cannot find matching toolchain ».
- Lancer le jeu avec Java 21 : `lancer-bureau.ps1` (PC) ou `lancer-bureau.sh` (Mac).
