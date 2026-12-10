# Producteur / consommateur : ne pas attendre le plus lent

> Fiche écrite à l'étape W3 (décembre 2026), avec le WebSocket du serveur web.

**🟢 L'idée en une image (junior)**

Le facteur ne reste pas devant chaque porte en attendant que l'habitant lise son courrier : il dépose la lettre dans la boîte et continue sa tournée. Chacun relève sa boîte à son rythme. Et une boîte qui déborde, on arrête de la remplir.

**🔵 Dans Ladybug (confirmé)**

*Le problème* : à chaque battement (40 ms), le fil du jeu envoie l'état de la partie à tous les navigateurs. Écrire dans une connexion lente peut bloquer plusieurs secondes : un seul joueur mal connecté figerait la partie de tous.

*La solution* : le fil du jeu (le **producteur**) dépose le message dans la file du navigateur et repart. Un autre fil (le **consommateur**) vide la file. C'est dans [`ClientConnection`](../../modules/ladybug-server/src/main/java/com/kycox/game/server/ClientConnection.java).

```java
// côté jeu : déposer, sans jamais attendre
if (!pending.offer(delivery)) {          // la file est pleine
    abandon(CloseStatus.SESSION_NOT_RELIABLE);
    return;
}
if (sending.compareAndSet(false, true)) { // personne ne vide la file : lancer un fil
    executor.execute(this::drain);
}
```

```mermaid
flowchart LR
    J[Fil du jeu] -->|offer| F[(File du navigateur<br/>100 messages au plus)]
    F -->|poll| S[Fil d'envoi]
    S --> N[Navigateur]
```

**🟣 Le recul (senior / vétéran)**

- *Principe* : séparer ce qui a un rythme imposé (le jeu) de ce qui a un rythme subi (le réseau).
- *La file doit être bornée.* Sans limite, un navigateur lent remplit la mémoire. Ici, 100 messages (4 secondes), puis la connexion est coupée.
- *Piège* : `ConcurrentWebSocketSessionDecorator`, de Spring, empêche deux fils d'écrire en même temps, mais le fil qui écrit reste bloqué. Il ne protège donc pas un fil unique comme celui du jeu.
- *Piège* : un message déposé juste après le dernier `poll`, avant que le consommateur ne rende la main. La boucle `do … while` de `drain` le rattrape.
- *En Java moderne* : un fil virtuel (Java 21) coûte si peu qu'on en lance un à chaque fois qu'une file est à vider.
- *Alternative* : ne garder que le dernier état et jeter les anciens. Plus économe, mais certains messages (le labyrinthe) ne doivent jamais se perdre.

**✏️ Exercice** : compter les connexions coupées pour lenteur, et l'écrire dans le journal du serveur à l'arrêt.
