# Les choix de Frédéric

Chaque ligne : le choix, puis le pourquoi. Dates au format JJ/MM/AAAA (2026).

## Architecture et outillage
- **Garder le XML Spring** : ajouter, retirer ou régler des fantômes sans recompiler. Refus explicite de le remplacer par du code Java.
- **XML externe prioritaire** (19/11) : un fichier posé à côté du jeu l'emporte sur celui du jar, selon la convention Spring Boot.
- **Démarrage par Spring Boot** (19/11, exigé) : interface Swing sous un profil « gui », absent des tests.
- **Fantômes par composition** : stratégie de déplacement, politique de vitesse, perception, au lieu d'une sous-classe par fantôme.
- **Réseau en dernier** (étape 9) : un hôte qui fait autorité, les clients n'envoient que leurs entrées. Les étapes précédentes le préparent.
- **Une branche par étape**, PR vers `develop` en merge commit. `develop` protégée depuis le 20/11 : tout passe par une PR, build vert sur Linux, Windows et macOS.

## Jeu
- **La visibilité dépend du personnage** (mode lampe) : ce qu'on voit dans le noir dépend du type de fantôme et de ses pouvoirs.
- **Labyrinthe dynamique** (idée de Hammed) : les quatre variantes retenues (portes, murs mobiles, murs déclenchés, labyrinthe généré), sur un socle commun.
- **Fusion « chemins cachés »** (03/12) : les portes deviennent des passages secrets, déclenchés à 1,75 case à vol d'oiseau. Fin du pouvoir « glisser un mur » à part.
- **Niveaux réglables** (28/11) : deux paramètres XML (`lastLevel`, `maxDifficultyLevel`), pas de menu.
- **Un fantôme humain éliminé repasse à l'ordinateur** (règle C50).

## Rendu
- **Garder le style à l'identique** (contours bleus fins, coins arrondis, pointillés) et refaire l'implémentation.
- **Garder les 4 rendus** (TilesRendering492/584, LinesRendering, TilesRenderingRedLines).

## Qualité
- ArchUnit : 53 boucles de packages existantes **gelées**, jamais regénérées pour faire passer une nouvelle boucle.
- Couverture JaCoCo, SonarQube Cloud, PIT ≥ 60 %.
- Pédagogie : chaque pattern a sa fiche à trois niveaux (junior, confirmé, vétéran) avec exercice.

## Release
- Workflow lancé à la main sur `master`, tag `vX.Y.Z`, jar joint à une GitHub Release. Version 0.8.0 publiée le 20/11.

## Conversations (05/12)
- **Sessions brutes dans un dépôt privé** (`ladybug-memoire-privee`), synthèses dans le dépôt public : le dépôt `ladybug` est public.
- **Sauvegarde des sessions à la clôture complète seulement**, pas à la clôture légère.
- **Un même jeu de règles sur Mac et PC** : `sauvegarde.sh` portable, skill `dashboard-local` transmis par le dépôt privé.
- **Opus pour l'audit des règles, Sonnet pour la clôture** : Frédéric a demandé si l'audit serait plus pertinent sous Opus, puis est revenu à Sonnet.
- Mémoire de Claude commune aux deux postes (`memoire/` du dépôt privé), échangée en début de session (`--arrivee`) et à la clôture complète ; en cas de modification des deux côtés, la version locale est gardée et le conflit annoncé.
- **Scripts de mémoire réservés à Ladybug** : ils refusent de tourner hors de la racine du dépôt (PR #124, question de Frédéric du 05/12/2026).
- **Article REX signé « rédigé par Claude Code »** (07/12) ; dans l'article, aucune date inventée : le tableau des étapes est sans dates.
- **Marathon de nuit sur GitHub** (07/12) : 20 machines en parallèle, gratuites (dépôt public), au lieu de 10 h sur le PC ; seulement si le build Linux est vert ; pas sur les PR.
- **Mac et PC** (07/12) : chaque script ou commande est livré pour les deux postes (`.cmd` et `.sh`).
- 08/12/2026 : règle ArchUnit « aucune boucle » sans registre (décision de Frédéric) ; 8.5 (cœur sans Spring) reportée tant que le réseau ou Android n'est pas un vrai chantier.
- 08/12/2026 : FPS : flèches relatives au cap, FOV 90°, rotation 450°/s, plan sans brouillard de guerre, fpsView local éteint par défaut (F8) ; WebSocket partout, libGDX commun.
- 09/12/2026 : `SoundDurations` interface du cœur, lecture .wav côté vue ; vérifier la couverture en local avant de pousser (script `couverture-branche`), sans attendre Sonar.
- 09/12/2026 choix : XML Spring commun (option 1) : `MazeTheme` (AWT) sort du XML, bean Java `ViewConfiguration` (desktop, `@Primary`) lu dans `maze.theme.*` de `ladybug.properties`. CodeQL passe en configuration avancée, sans analyse pour `.claude/`, `doc/` et `.md` ; Sonar sautait déjà la doc. Installateur Windows retiré du README (« pas d'installateur Windows »).
- 10/12/2026 : web avant I17b ; une partie à la fois, comptes créés par Frédéric, Render gratuit (« je ne veux rien administrer »), TypeScript + PixiJS ; sons et fruits à refaire par Frédéric.
- 10/12/2026 : front web (W4) : TypeScript 6.0.3, Node téléchargé par Maven, personnages tirés des fantômes de la partie, rendu en traits d'abord (les trois autres avant la mise en ligne), `main.ts` testé comme le reste.
- 11/12/2026 : W4b : interpolation avec une image de retard ; réseau à part (W4c) ; mode debug autorisé par le serveur seul ; `ladybug.startLevel` ; version du protocole inchangée.
- 11/12/2026 : W4c : pas d’envoi des seules différences entre images ; irrégularité d’arrivée laissée en l’état tant qu’elle ne se voit pas.
- 11/12/2026 : pour le web, Frédéric veut « très simple » : après avoir envisagé comptes, base et scores, il choisit une salle d’attente sans compte.
- 12/12/2026 : départ au clic de l’organisateur seulement, plutôt qu’automatique, après que le second joueur n’a pas eu le temps de choisir.
- 12/12/2026 : lampe : chaque joueur ne voit que la sienne et c'est le serveur qui décide, pour empêcher la triche ; un spectateur voit tout, comme avant.
- 13/12/2026 (Frédéric) : salle web sans petit nom, seul le personnage s’affiche ; boy-scout automatique à chaque tâche qui modifie du code.
- 13/12/2026 (Frédéric) : un contexte Spring par partie, 3 au plus ; en-tête de copyright 2026 sur les fichiers touchés ; tests locaux au choix de Claude.
- 14/12/2026 (Frédéric) : garder les anciens sons ; plus d'annulation du décompte web, pour charger le niveau dès le clic.
- 14/12/2026 — Langues : anglais par défaut, français selon le poste ou le navigateur ; le serveur envoie des codes et chaque client écrit la phrase.
- 16/12/2026 (Frédéric) : vies réservées aux joueurs ; pour les tags des tests, « je te laisse choisir ».
- 17/12/2026 : pas de Spring Security pour l'instant (le filtre d'accès suffit, comptes en W5) ; pas de `render.yaml` (réglages à la main) ; piste B (images en différence) plutôt que baisser la cadence.
- 22/12/2026 (Frédéric) : les deux salles dans le style du web, sans poursuite, listes du web pilotées au clavier ; PR du menu fusionnée avant celle des salles (branches empilées).
- 26/12/2026 : coller au clavier seulement (« juste Ctrl+V »), puis aussi sur Mac et Linux ; pas de correction automatique sur la PR.
- 28/12/2026 (Frédéric) : même départ sur web et bureau, niveau puis « Prêt » une seconde chacun, puis 3, 2, 1 ; chiffres romains sur le bureau (« en mode roman »).
- 29/12/2026 (Frédéric) : intro inspirée de Micro Machines 2 et de la lampe de Pixar, moins de parcours mais autant de bleu, vitesse normale ; une amélioration vaut pour le bureau et le web, et bientôt Android.
- 30/12/2026 (Frédéric) : le code d’accès peut se donner dans la commande du bureau, sans jamais aller dans le dépôt.
- 31/12/2026 (Frédéric) : le projet Android avant les commandes au doigt ; glisser et croix au choix ; les quatre styles de murs et l'habillage OXiane voulus dans le jeu Android, droits à voir plus tard.
- 02/01/2027 (Frédéric) : menu et départ composés « dans le même style que la musique du jeu » ; l'intro du web reste muette, sans écran « Cliquez pour commencer ».
