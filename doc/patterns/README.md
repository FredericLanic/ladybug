# Fiches de patterns de Ladybug

Chaque fiche explique une technique introduite dans Ladybug, avec le vrai code du jeu, à trois niveaux de lecture :
- 🟢 junior : l'idée en une image ;
- 🔵 confirmé : le code de Ladybug, avant et après ;
- 🟣 vétéran : le recul, les limites et les alternatives.

Chaque fiche se termine par un petit exercice facultatif.

Les outils qui surveillent le code (ArchUnit, JaCoCo, SonarQube Cloud, CI, robot, Dependabot, Graphify) ont leurs propres fiches, au même format : [doc/qualite](../qualite/README.md).

| Fiche | En une phrase | Étape |
|---|---|---|
| [Test unitaire](test-unitaire.md) | Vérifier automatiquement une petite partie du jeu, sans le lancer. | 3 |
| [Command](command.md) | Une action venue d'ailleurs est mise de côté, puis jouée par la boucle au bon moment. | 15b (W2a) |
| [Producteur / consommateur](producteur-consommateur.md) | Le jeu dépose les messages dans une file, un autre fil les envoie : un navigateur lent ne fige rien. | 15b (W3) |
| [Game Loop / Update Method](game-loop.md) | Une seule horloge, la boucle du jeu, fait avancer tout ce qui dépend du temps, battement par battement. | 3 (3.5.1), 15b (W4b) |
| [Configuration externalisée](configuration-externalisee.md) | Régler le jeu (fantômes, apparence) avec des fichiers posés à côté, sans recompiler ; profil « gui » pour charger le jeu sans écran. | 2 |
| [Golden master](golden-master.md) | Figer le journal d'une partie de référence pour voir tout changement de comportement, au battement près. | 3 (3.5.2) |
| [Test de mutation](test-de-mutation.md) | Glisser de petites erreurs dans le code pour vérifier que les tests les détectent : tester les tests. | 3 (3.5.5) |
| [Value Object](value-object.md) | Une position immuable (`record Position`) : se déplacer, c'est prendre une nouvelle position ; le modèle n'utilise plus rien d'AWT. | 4 (4.3) |
| [Extract Class](extract-class.md) | Couper une classe qui fait deux métiers : `ScreenData` devient `Maze` (le jeu) et `MazeOutline` (le contour des murs, côté vue), une seule liste de cases à tenir à jour ; puis `LevelState` (état partagé) et `LocalPreferences` (réglages du poste). | 4 (4.4, 4.5) |
| [Snapshot](snapshot.md) | À chaque battement, le jeu envoie une photo figée de la partie (`GameSnapshot`) : vues, sons, manette et journal des tests ne lisent qu'elle. | 4 (4.6) |
| [Strategy](strategy.md) | Une interface, plusieurs façons de choisir où aller : `ChaseStrategy`, `AmbushStrategy`, `WanderStrategy` remplacent un `switch` de `Ghost` ; la vitesse a ses politiques. | 6 (6.1, 6.2a) |
| [Decorator](decorator.md) | La rage de Krok (`RageSpeed`) emballe la vitesse standard au lieu de la recopier : même interface, un pouvoir en plus, assemblé dans le XML. | 6 (6.2a, 6.2b) |
| [Composition plutôt qu'héritage](composition-plutot-qu-heritage.md) | `Krok`, `Fizz`, `Blub`, `Zorg` ne sont plus des classes : un seul `Ghost`, assemblé par le XML (nom, couleur, stratégie, vitesse). | 6 (6.5) |
| [Specification](specification.md) | La règle « que voit-on en mode lampe ? » sort du code de dessin : `VisibilityRule` et `Perception`, testables sans fenêtre. | 6 (6.3, 6.4) |
| [Null Object](null-object.md) | Une valeur de repli (image, stratégie, échelle de difficulté) plutôt qu'un plantage, et le danger d'un repli qui masque une erreur. | 6 (6.1, 6.6, I24) |
| [Builder](builder.md) | Les 8 réglages du générateur de niveaux se donnent par leur nom (`GeneratorSettings.builder().secretDoors(2).build()`) au lieu de 8 nombres à la suite. | 7 bis (7 bis.3) |
| [Raycasting](raycasting.md) | Fabriquer une vue 3D à la première personne avec un rayon par colonne d'écran sur le plan 2D (`RayCaster`, `FpsRenderer`). | 10 (I27) |
| [Pilote de l'ordinateur](pilote-ordinateur.md) | Une carte des distances (parcours en largeur) et quatre règles sans hasard font jouer un Ladybug : fuir, chasser, méga-gomme, gommes ; mesuré, testé, rejouable. | 15c (5b, 5c, 5e) |
| [Object Pool](object-pool.md) | Garder les images et les textes du navigateur et les déplacer, au lieu de les recréer à chaque message. | 15b (W4b) |
