# Réduction de la dette technique (plan du 02/01/2027)

Relecture ciblée de `develop` : Sonar presque vierge, la dette est dans la conception.
Une PR par étape, un commit par sous-étape, diff montré avant. Clean Code, Clean Architecture et boy-scout à chaque fois.

| Étape | Contenu | État |
|---|---|---|
| A | Petits ménages : un seul `moveOneStep()`, `FIXME` de `MainFrame`, `FONT_PATH` | faite (PR 390) |
| B | Messages WebSocket : tests par message, `switch` exhaustif, `ClientRequests` et `ConnectedClient`, fin du booléen de réglages | faite (PR 391) |
| C | Règles d'écoute communes : `sound-rules.json` lu par `SoundRulesTest` et `sounds.test.ts` | faite (PR 392) |
| D | Page web : découper `startPage` (vies, salle, affichage, actions, manette) ; filet `page.test.ts` | faite (PR 393) |
| E | `LocalGameControls` à part de `ControlTarget` (5 méthodes vides en ligne) ; `NetworkController` et `WaitingRoom` vers `server.controller`, règle ArchUnit mise à jour sans l'assouplir | faite |
| F | Hasard par partie : `GameRandom` en objet injecté, golden masters identiques ; conception délicate (Opus) | à faire |
| G | Alléger `GameModel` : `System.exit` hors du cœur, `GameSetup`, `PauseControl`, retirer les passe-plats, booléens `solo` de `WaitingRoom` et `GameModel` | à faire |

Ordre : A → G. F avant G (les deux touchent les assemblages). Après G, lire le rapport PIT.

Écarté : déplacer `KeyboardController` et `StartupFailure` (gain faible) ; `instanceof` sur `ServerMessage` côté client Java (PR à part si besoin) ; Dependabot et Java 25 (reportés).
