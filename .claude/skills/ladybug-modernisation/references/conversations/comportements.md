# Comment Frédéric travaille avec Claude Code

## Les habitudes
- **Discuter avant d'agir** : aucune branche, build ou commit sans un « vas-y » explicite. Même après approbation d'un plan.
- **Étapes courtes** : une branche par étape, un commit par sous-étape, le diff montré avant chaque commit.
- **Finir la PR avant la suivante** : fusion et mise à jour des documents terminées avant de commencer la suite.
- **Pas de commit sur `develop`**, même pour de la documentation.
- **Boy-scout** : de petits nettoyages `[Nettoyage]` dans les fichiers touchés, jamais de gros chantier en douce.
- **Tâches structurées** : objectif, tâches, fichiers, vérification, décision.
- **Tout retenir** : chaque discussion est consignée dans le journal ; plan, skill et PDF restent synchronisés.

## Ses réflexes
- Demande l'**avis de Claude** avant de trancher (architecture, ordre des étapes, techno).
- Réponses brèves : « oui », « vas-y », « ok ». Pose des questions ouvertes (« qu'en pense Claude Code ? »).
- Teste lui-même le jeu et remonte les bugs (téléporteur, manette Xbox sous Windows, ping-pong dans un tunnel).
- Fait tourner des démos et marathons de nuit, puis relit le journal.
- Note ses idées au fil de l'eau (I20, I24, I28…) sans les coder tout de suite.

## Coût et modèle
- Règle du 26/11 : le modèle **le moins cher** qui fait bien la tâche. Sonnet par défaut, Haiku pour les longues sorties, Opus pour une conception difficile (générateur de niveaux).
- Économie de tokens : lire des extraits, `mvn -q`, journal alimenté sans relecture complète.
- Dashboard, pages et sauvegarde : seulement à la clôture.

## Vocabulaire
- Réponses en français, accessibles. Code en anglais, commentaires et Javadoc en français.
- Pas de « il faut » : reformuler.
- Niveau Java intermédiaire : expliquer avec des exemples Ladybug.

## Ajouts du 05/12
- « Fusionné » vaut ordre : pull de `develop` et suppression des branches locales fusionnées (`-d`, jamais `-D`), sans redemander.
- Teste lui-même sous Windows et remonte les problèmes précis (accents illisibles).
- Choisit un plan parmi des options présentées (A, B, C), puis dit « vas-y ».
- Demande « je veux que tout marche sur PC comme sur Mac » : lance l'audit lui-même (`/doctor prompt-audit`) et veut que les règles soient sauvegardées pour le PC.
- « Fais le job » vaut feu vert pour la suite proposée ; quand il est perdu, il préfère que Claude fasse (captures comprises) plutôt qu'une marche à suivre.
- Veut une branche et une PR même pour la documentation : il a interdit l'envoi direct sur `develop` (07/12).
