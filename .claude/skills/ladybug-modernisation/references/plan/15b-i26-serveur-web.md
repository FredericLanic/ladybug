## I26 : serveur web, jouable depuis internet (cadrage validé le 10/12/2026)

**Objectif** : jouer à Ladybug dans un navigateur, depuis internet, après connexion par identifiant et mot de passe. Entre proches, à 0 €/mois, sans rien administrer (ni Linux, ni certificat, ni nom de domaine).

### Choix de Frédéric
- **Ordre** : le web maintenant. La partie serveur de l'étape 9 et I26 passent devant ; I17b, I27 et I18 attendent. Remplace l'ordre du 08/12 sur ce point.
- **Parties** : une seule à la fois, 4 ou 5 personnes ; les connectés en trop regardent. Ladybug et fantômes humains, comme dans le salon actuel.
- **Comptes** : créés par Frédéric seulement, sans e-mail ; un joueur change son mot de passe en le demandant à Frédéric. Ni scores ni niveau gardés au début.
- **Hébergement** : Render, offre gratuite.
- **Front** : TypeScript, PixiJS, Vite ; même apparence que le jeu actuel ; ordinateur d'abord (pas de tactile), sans vue FPS.
- **Qualité** : TypeScript testé et suivi par Sonar dès le début ; aucune date imposée.
- **Plus tard** : `--host` / `--join` depuis l'application de bureau, découverte LAN (9.7), scores par joueur, tactile, FPS web.

### Architecture
- `modules/ladybug-protocol` : les messages (records, JSON, numéro de version).
- `modules/ladybug-server` : Spring Boot, WebSocket, boucle de jeu, connexion. Réutilise `ladybug-core` et `ladybug-spring` (autre `SnapshotPublisher`). Aucune dépendance vers `desktop` ou `swing`.
- `modules/ladybug-web` : front, construit par un plugin Maven (donc Node dans `build.yml`) et servi par le jar du serveur : une seule chose à déployer.

### Protocole
- JSON sur WebSocket, version annoncée à la connexion.
- Navigateur → serveur : touches et choix du salon, jamais d'état de jeu.
- Serveur → navigateur : `GameSnapshot` à chaque battement (40 ms) ; le labyrinthe seulement quand `layoutVersion` change, et à la connexion. Sons joués par le front (Web Audio) d'après le snapshot.
- Dans le cœur : `PlayerInputs` et `Lobby` sont indexés par `InputSource` (appareils physiques) ; ajouter l'association joueur connecté → personnage, golden master identique.
- **Un seul fil pour le jeu** : les messages arrivent sur d'autres fils, ils sont mis en file et lus par la boucle (Swing faisait tout sur son fil d'affichage).
- Boucle : `BeatPacer` (déjà dans le cœur) et un exécuteur planifié ; horloge et exécuteur remplaçables dans les tests.

### Connexion et sécurité (dépôt public : aucun secret dedans)
- Spring Security ; mots de passe hachés BCrypt, liste des comptes dans les réglages secrets de Render.
- Connexion WebSocket protégée (session et contrôle de l'`Origin`), pas seulement les pages ; essais de mot de passe limités.
- HTTPS fourni par Render (adresse `onrender.com`).

### Hébergement : Render gratuit (recherche web du 10/12/2026, à revérifier avant W8)
- Conteneur Docker (pour Java), reconstruit depuis GitHub.
- Mise en veille après 15 minutes sans message entrant, réveil d'environ une minute ; la partie en cours est perdue.
- Disque non conservé : rien à écrire sur le serveur (le niveau sauvegardé est perdu).
- 750 heures gratuites par mois. Puissance et bande passante à mesurer avec 25 messages par seconde et par joueur.

### Limites de la première version
- Pas de prédiction côté navigateur : chaque touche fait l'aller-retour.
- Le snapshot contient les zones cachées (`hiddenCells`, `disguisedCells`) : un joueur curieux peut les lire jusqu'à W9.

### Sous-étapes (une branche et une PR chacune ; 80 % par classe modifiée)
| Étape | Contenu | Vérification |
|---|---|---|
| W1 | module `ladybug-protocol` | tests aller-retour des messages |
| W2 | boucle sans Swing, assemblage d'une partie côté serveur, entrées d'un joueur connecté | tests, golden master identique |
| W3 | serveur WebSocket, une partie | client Java de test, taille des messages mesurée |
| W4 | front : dessin du snapshot et clavier, tests TypeScript, Sonar, `build.yml` | partie jouée en local |
| W5 | comptes et connexion | tests des refus |
| W6 | salon à plusieurs, spectateurs, joueur déconnecté (reprendre la règle C57 des manettes, à confirmer) | deux navigateurs |
| W7 | sons et écrans | essai à la main |
| W8 | mise en ligne : Dockerfile, Render, revue de sécurité | partie depuis l'extérieur |
| W9 | filtre anti-triche par perception (9.4) | tests de perception |

### À régler en route
- Versions de PixiJS, Vite, TypeScript : Context7 (à autoriser avec `/mcp`) avant W4.
- Branche que Render déploie (`develop` ou versions publiées) : à décider en W8.
