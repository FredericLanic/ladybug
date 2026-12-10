## Étape 9 : mode réseau (plus tard, progressivement)
10/12/2026 : la partie serveur est avancée avec I26, voir `15b-i26-serveur-web.md`. `--host` / `--join` et la découverte LAN (9.3, 9.7) viennent plus tard.

Architecture : **un hôte qui fait autorité**.
- L'hôte fait tourner le seul `GameModel`.
- Les clients envoient uniquement leurs entrées.
- L'hôte renvoie un `GameSnapshot` à chaque tick.

9.1 Protocole simple : **WebSocket** et records sérialisés, sans framework lourd (WebSocket décidé le 08/12/2026 à la place des sockets TCP bruts : un seul protocole pour les clients desktop, web et Android).
9.2 `NetworkInput`, une nouvelle implémentation de `PlayerInput` (étape 5).
9.3 Lanceur : modes **héberger** (`--host`) et **rejoindre** (`--join host:port`). Le client n'assemble que la vue et l'envoi des entrées.
9.4 Chaque client a sa propre vue, avec son personnage comme observateur. L'hôte peut n'envoyer à chaque client que ce que son personnage perçoit (anti-triche).
9.5 Les éléments décidés par l'hôte (mode lampe, tirages aléatoires) sont transmis. Les préférences restent locales.
9.6 **Labyrinthe dynamique en réseau** : l'hôte seul décide des changements de murs (étape 7 bis), qui voyagent dans le `GameSnapshot`. Un client qui utilise le pouvoir « agir sur les murs » (6.7) envoie une demande, et l'hôte la valide.
9.7 **Réseau local (LAN)** (08/12/2026) : le serveur est le même que pour le web, lancé sur une machine de la maison ; il s'annonce sur le réseau local (broadcast UDP) pour que les clients le trouvent sans taper d'adresse.
