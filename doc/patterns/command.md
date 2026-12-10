# Command : mettre une action de côté pour la jouer au bon moment

> Source : « Gang of Four », *Design Patterns* ; Robert Nystrom, *Game Programming Patterns*, chapitre « Command ». Fiche écrite à l'étape W2a (décembre 2026), avec la boucle commune du serveur web.

**🟢 L'idée en une image (junior)**

Au restaurant, le client ne va pas en cuisine remuer les casseroles. Il passe une commande, écrite sur un bon, et le cuisinier prend les bons dans l'ordre, quand il est prêt. Plusieurs clients peuvent commander en même temps : en cuisine, une seule personne touche aux casseroles.

**🔵 Dans Ladybug (confirmé)**

*Le problème* : le jeu n'a qu'un fil pour lui. Au bureau, le clavier, les manettes et le timer passent tous par le fil Swing, donc personne ne se marche dessus. Sur le serveur, les messages des navigateurs arriveront sur **d'autres fils**, y compris au milieu d'un battement. Modifier le modèle à ce moment-là donnerait des bogues impossibles à rejouer.

*La solution* : celui qui reçoit le message ne touche pas au jeu. Il dépose une action avec [`GameLoop.submit`](../../modules/ladybug-core/src/main/java/com/kycox/game/engine/model/GameLoop.java), et la boucle l'exécute avant le battement suivant, sur son fil.

```java
// sur le fil du réseau : on range l'action, rien d'autre
gameLoop.submit(() -> playerInputs.ladybug().request(GameMainConstants.POINT_LEFT));

// dans GameLoop, sur le fil du jeu
public void wakeUp() {
    var beats = beatPacer.beatsDue(nanoClock.getAsLong());
    for (var i = 0; i < beats; i++) {
        runCommands();     // les actions déposées, dans leur ordre d'arrivée
        gameModel.beat();  // puis le battement
    }
}
```

```mermaid
flowchart LR
    N["Message réseau<br/>(autre fil)"] -->|"submit(action)"| F["file d'attente"]
    H["Hôte de la boucle"] -->|"wakeUp()"| L["GameLoop"]
    F --> L
    L -->|"1. les actions"| M["GameModel"]
    L -->|"2. beat()"| M
```

La file est une `ConcurrentLinkedQueue` : elle accepte des dépôts venant de plusieurs fils sans `synchronized`.

**Une autre forme dans le projet** : [`LobbyCommand`](../../modules/ladybug-core/src/main/java/com/kycox/game/engine/model/LobbyCommand.java). Les actions du salon y sont des `record` (`MoveRow`, `Confirm`, `Claim`…) réunis par une interface `sealed`. Là, la commande est une **donnée** : le salon la lit et décide quoi faire. Dans la file de `GameLoop`, la commande est un `Runnable` : elle porte elle-même son code.

**🟣 Le recul (senior / vétéran)**

- *Principe* : séparer « qui demande » de « qui exécute, et quand ». Le réseau ne connaît pas le rythme du jeu, la boucle ne connaît pas le réseau.
- *En Java moderne* : `Runnable` et une lambda suffisent, sans interface `Command` ni une classe par action. Des `record` deviennent utiles pour **relire** une commande : la transporter, la rejouer, l'annuler.
- *Quand ne pas l'utiliser* : quand l'appelant est déjà sur le fil du jeu. Le clavier et les manettes du bureau appellent donc le modèle directement.
- *Pièges* :
  - capturer dans la lambda une valeur qui aura changé au moment de l'exécution ;
  - lire l'état du jeu **avant** de déposer l'action : le test (« la partie est-elle en cours ? ») se fait à l'intérieur de la commande ;
  - une commande qui lève une exception : `GameLoop` la note et continue, pour qu'un joueur n'arrête pas la partie des autres ;
  - une file sans limite : un client trop bavard la remplit. La limite se posera à la réception des messages (W3, W5).

**✏️ Exercice**

Notez dans une liste chaque commande exécutée, avec le numéro du battement. Que vous manque-t-il pour rejouer la partie à l'identique ? (Indices : la graine de `GameRandom`, et un `record` à la place du `Runnable`.)
