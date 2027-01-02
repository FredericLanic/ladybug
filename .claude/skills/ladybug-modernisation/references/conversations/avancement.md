# Avancement et étapes ajoutées

État au 05/12/2026 : dernière PR fusionnée n° 122.

## Les étapes
| Étape | Sujet | État |
|---|---|---|
| 0 | Outillage et état de référence | fait |
| 1 | Socle (build, versions, manette optionnelle, CI) | fait |
| 2 | Lanceur et XML externe | fait (19/11) |
| 3 | Tests (golden master, robot) | fait |
| 4 | Découplage du modèle | fait (20/11) |
| 5 | `PlayerInput` | fait (20/11) |
| 5 bis | ArchUnit, JaCoCo, Sonar | fait (21/11) |
| 6 | Fantômes configurables et perception | fait (29/11) |
| 7 | Niveaux en fichiers, rendu, générateur | en cours (7A à 7F-3 faits) |
| 7 bis | Labyrinthe dynamique | socle et chemins cachés faits |
| 8 | Langage moderne, ménage, documentation | à venir |
| 9 | Réseau | à venir |
| 10 | Optionnel | à venir |

## Étapes et sujets ajoutés en route
- **5 bis** (ArchUnit, JaCoCo, Sonar) : décidée le 20/11, intercalée avant l'étape 6.
- **I20** : salon (choix des personnages et des appareils), 20/11 à 22/11.
- **Release 0.8.0** : ajoutée au calendrier le 20/11.
- **I21** : écran d'ouverture animé.
- **I24** : nombre de niveaux réglable (partie B le 29/11, partie A le 09/12 : victoire au niveau 30, PR #190).
- **7 bis** : labyrinthe dynamique, né de l'idée de Hammed.
- **Chemins cachés** : fusion de 6.7 et 7F-2 (03/12).
- **I26** : techno du front web ; **I28** : plusieurs Ladybug ; **I29** : labyrinthe qui change en pleine partie (07/12, idée possible).
- **Outillage** : CI rapide pour les PR de documentation, aperOX, sauvegarde des sessions (Mac et PC) vers le dépôt privé.

## Prochaines pistes
- Premier essai sous Windows (accents, dossier des sessions, Python).
- Rejouer les parties 2 à 20 du marathon.
- Terminer l'étape 7, puis étapes 8 et 9.
- Résoudre la manette Xbox sans fil sous Windows (D27).
- 07/12 : présentation aperOX terminée (35 pages, PR #128 à #130). Reste à répéter la démo avant février.
- **07/12** : fin de 7 bis (7 bis.2 murs mobiles mise de côté, 7 bis.3 close par 7F-3 + Builder) ; le marathon des téléporteurs passe sur GitHub, chaque nuit (PR #133 à #135).
- **08/12** : marathon 20/20 OK, l'étape 7 peut être close (décision de Frédéric) ; aide-mémoire `doc/commandes.md`, documents périmés dans `doc/_archives/`, `CLAUDE.md` allégé après `/doctor` (PR #138 à #140).
- 08/12/2026 : étapes 7, 7 bis et 8 closes. D29 soldée (53 → 0 boucle, règle ArchUnit simple), paquets `maze` et `body.action`, `ARCHITECTURE.md`, `package-info.java`, graphe Graphify final. 8.5 reportée. Prochaine : étape 9 (réseau).
- 08/12/2026 : quatre objectifs (LAN, back+front web, Android, FPS avec plan) ; ordre 8.5 → I17 → I27 → étape 9 → I18 → I26 ; prototype FPS fait avant tout le reste (PR #156).
- 09/12/2026 : 8.5b terminée (PR #160 à #163) : futur cœur sans AWT, Swing ni javax.sound, 70 écarts Spring gelés ; prochaine : 8.5c.
- 09/12/2026 : I24 partie A (PR #190) : `lastLevel` = 30, victoire et écran du score final, niveau enregistré effacé ; 1164 tests. Prochaine : I17 (client libGDX), puis I27, étape 9, I18, I26.
- 10/12/2026 : tests du cœur (PR #195) : PIT 64,9 → 87,2 %, 1383 tests ; défaut probable du son de téléportation à confirmer. Prochaine : I17b.
- 10/12/2026 : serveur web (I26) avancé avant I17b : cadrage et conception au plan (`15b`, PR #197 à #199). Prochaine : W1 (module `ladybug-protocol`) ; I17b, I27, I18 attendent.
- 10/12/2026 : W1 faite (PR #201) : module `ladybug-protocol` (messages, `MessageCodec`, test de contrat), 1416 tests. Prochaine : W2.
- 10/12/2026 : W2a, W2b et W3 faites (serveur WebSocket, PR #205) ; W4a commencée : la page se connecte, lance une partie et envoie les flèches (dessin à venir).
- 10/12/2026 : W4a terminée (PR #206) : le jeu se joue dans le navigateur, 1482 tests Java et 55 Vitest. Prochaine : W4b (mouvement fluide, états des fantômes, mesure du réseau).
- 11/12/2026 : W4b terminée (PR #209) : front web fluide, animations, portes, lampe, mode debug, couloirs cachés ; 1489 tests Java et 101 Vitest. Prochaine : W4c (réseau).
- 11/12/2026 : W4c faite (PR #211) : compression déjà active (environ 5 ko/s), page en `no-cache` ; W4 terminée. Prochaine : W5 (comptes).
- 11/12/2026 : W6a faite (salle d’attente web, PR #214), jeu essayé sur PC et Mac en réseau local ; fantômes renommés (PR #215).
- 12/12/2026 : W6b faite (bouton « Prêt », PR #218), essai réussi sur deux PC Windows 11.
- 12/12/2026 : W9a faite (lampe filtrée par le serveur, protocole 2, PR #220) et bannières de démarrage (PR #221).
- 13/12/2026 : salle d’attente allégée (une ligne par joueur, cadre au centre ; fantômes rendus à l’ordinateur après une partie, PR #223).
- 13/12/2026 : menu et sessions web cadrés (S1 à S8) ; S1 faite, plusieurs parties sur le serveur (PR #226).
- 13/12/2026 : S2 faite, protocole version 3 pour le solo et les sessions (PR #228).
- 13/12/2026 : S3 faite, le serveur gère le solo, les sessions à code et les réglages par partie (PR #230).
- 13/12/2026 : S4 faite, partie commune permanente hors limite ; lecture seule reportée en S5 (PR #232).
- 13/12/2026 : S5 faite, menu web, Paramètres et Crédits ; lecture seule reportée en S7, « Quitter » en S6 (PR #234).
- 13/12/2026 : S6 faite, Solo, « Rejouer » et « Quitter » dans le navigateur (PR #237) ; jar du serveur réécrit à chaque build (PR #236).
- 13/12/2026 : S7 faite, sessions à code dans le navigateur, partie commune en lecture seule, menu et bandeau de jeu retouchés (PR #239 à #241) ; essai à deux PC à faire.
- 13/12/2026 : S8 faite, « menu et sessions » web terminé, essai à deux PC réussi ; suite : plusieurs Ladybug.
- 13/12/2026 : README en anglais et noms des fantômes du jeu partout (PR #243 et #244) ; clôture complète.
- 14/12/2026 : images du jeu dans `ladybug-core`, sons joués par la page web, niveau affiché dès le clic et menu centré (PR #251 à #253).
- 14/12/2026 : plusieurs Ladybug, tranche 3 (réseau et web) fusionnée (PR #260) ; reste la salle et les réglages (tranche 4), l'ordinateur intelligent (5) et le bureau (6).
- 16/12/2026 : sons libres CC0, vies réservées aux joueurs (protocole 10) et tags sur les tests (PR #276 à #279) ; 1682 tests Java ; suite : tranche 6, le bureau Swing.
- 17/12/2026 : W8 (mise en ligne) terminée : Render gratuit, code d'accès, limites, Dockerfile, en-têtes de sécurité (PR #281 à #287) ; suite W10, images en différence (`etape-w10-delta`, B1 faite).
- 19/12 : chantier du scan du projet terminé (PR #291 à #303) : tampon de lecture, Sonar, refactorings C à F sous golden master, D38, règles dans CLAUDE.md.
- 22/12/2026 : menu du bureau (#328) et salles (#329) au rendu de la page web : fenêtre sans labyrinthe, police simple, cadres de 300 px, formulaire en ligne avec le nombre de joueurs ; suite possible : survol et saisie du code, `ScreenFrame`.
- 25/12/2026 : sur le bureau, Multijoueur, Paramètres et Crédits s'ouvrent sous leur entrée (PR #338).
- 26/12/2026 : menus et salles du bureau à la souris, coller le code de session avec Ctrl+V ou Cmd+V (PR #339).
- 29/12/2026 : départ commun au web et au bureau (« Niveau », « Prêt ? », 3, 2, 1), protocole 12 (PR #347) ; « Prêt » en salle en ligne (#345), « Code d’accès requis » (#346).
- 29/12/2026 : manette sur la page web (PR #350), intro C'hoari Kylo au bureau (PR #351) puis sur la page web (PR #352).
- 29 et 30/12/2026 : menus du bureau et du web alignés (PR #362 à #365) ; bureau en ligne : manette, réveil du serveur, code d’accès, son, gomme sur téléportation au web (PR #366).
- 31/12/2026 : C'hoari Ladybug sur le téléphone : projet `android/` (PR #374), puis commandes au doigt et pause (PR #375) ; reste A4d, A5 et A4 bis.
- 01/01/2027 : A5 terminée, finitions de la démo Android (PR #379 à #385) : sons, muet, vibration, icône, CI, textes, croix seule, intro C'hoari Kylo.
- 01 et 02/01/2027 : musique d'ambiance en jeu à la place de la sirène (PR #387), puis nouveaux sons sur toutes les versions : battement pendant la peur, menu et départ de niveau composés pour le jeu, musique d'intro hors web (PR #388).
