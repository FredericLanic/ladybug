# Mettre le serveur de Ladybug en ligne

État décrit : étape W8d (conteneur, proxy, en-têtes de sécurité). La mise en ligne elle-même est l'étape W8e.

## 1. Ce que contient le dépôt

| Fichier | Rôle |
|---|---|
| `Dockerfile` | construit le serveur depuis les sources (page web comprise), puis ne garde que le jar ; tourne sans les droits administrateur |
| `.dockerignore` | laisse hors de l'image `.git`, `doc`, `target`, `node_modules`… |
| `.github/workflows/build.yml` | construit l'image à chaque pull request (sous Linux), sans la publier : une faute dans le `Dockerfile` se voit avant la mise en ligne |

Ce que l'image règle d'elle-même :

- le port vient de la variable `PORT` de l'hébergeur (8080 sinon), et le serveur écoute sur toutes les adresses ;
- `SERVER_FORWARD_HEADERS_STRATEGY=framework` : le serveur lit les en-têtes `X-Forwarded-*` du proxy HTTPS, sans quoi le contrôle d'origine du WebSocket refuse les navigateurs (l'adresse publique est en `https`, le serveur ne voit que du `http`) ;
- `LADYBUG_ACCESS_REQUIRED=true` : le serveur refuse de démarrer sans code d'accès, ou avec `secureCookie=false` ;
- `JAVA_OPTS` borne la mémoire de Java (65 % de celle du conteneur).

## 2. Variables à régler chez l'hébergeur

| Variable | Valeur |
|---|---|
| `LADYBUG_ACCESS_CODE` | le code d'accès, d'au moins 10 caractères. **Secret** : jamais dans le dépôt, jamais dans un message |
| `LADYBUG_ACCESS_REQUIRED` | déjà `true` dans l'image |
| `LADYBUG_DEBUG` et `ladybug.debug` | **ne jamais les définir** : le mode debug envoie au navigateur les zones cachées |
| `LADYBUG_MAXCONNECTIONS`, `LADYBUG_MAXGAMES`… | facultatifs, à ajuster après les mesures de W8e |

Pour fabriquer un code aléatoire de 20 caractères (à lancer sur son poste, sans le copier dans un message ni dans un fichier du dépôt) :

```powershell
-join ((48..57) + (65..90) + (97..122) | Get-Random -Count 20 | ForEach-Object { [char]$_ })
```

Un code est refusé s'il fait moins de 10 caractères ; un mot du dictionnaire se devine, d'où le tirage au hasard.

## 3. Render (à faire à la main, W8e)

Les réglages de Render changent : à revérifier dans son tableau de bord au moment de créer le service.

1. Créer un service web, type Docker, relié au dépôt GitHub, offre gratuite.
2. Branche : `develop`, déploiement **à la demande** (pas à chaque fusion).
3. Chemin de santé : `/access` (la page du code répond 200 sans cookie).
4. Ajouter la variable secrète `LADYBUG_ACCESS_CODE`.
5. Ouvrir l'adresse en `onrender.com`, saisir le code, jouer.

L'offre gratuite met le serveur en veille après 15 minutes sans message : le premier arrivant attend environ une minute et la partie en cours est perdue.

## 3 bis. Garder le serveur éveillé la journée (Synology, 19/12/2026)

Pour éviter la veille de l'offre gratuite, le Synology de Frédéric envoie une requête GET toutes les 10 minutes, de 6 h à 22 h. La page `/access` répond 200 sans cookie ni code d'accès : le Synology ne connaît aucun secret, et ces requêtes ne comptent pas parmi les codes faux.

Réglage dans le DSM : **Panneau de configuration → Planificateur de tâches → Créer → Tâche planifiée → Script défini par l'utilisateur**.

| Onglet | Réglage |
|---|---|
| Général | nom `Réveil Ladybug`, compte ordinaire (pas `root`) |
| Programmation | quotidien, première exécution 06:00, toutes les 10 minutes, dernière exécution 22:00 |
| Paramètres de tâche | mail « uniquement lorsque le script se termine anormalement » (facultatif) |

Script (l'adresse réelle du service remplace `<service>`) :

```sh
curl -fsS -o /dev/null --max-time 90 https://<service>.onrender.com/access
```

- `--max-time 90` laisse au serveur le temps de se réveiller ; `-f` fait échouer la tâche si la réponse n'est pas 200, d'où le mail.
- Le serveur s'endort vers 22 h 15 ; la nuit, le premier joueur attend environ une minute.
- Environ 500 heures par mois (16 h × 31 jours), sous les 750 heures gratuites annoncées par Render (à revérifier dans son tableau de bord).
- Un redéploiement redémarre toujours le serveur et coupe la partie en cours.

## 4. Essayer l'image sur son poste (si Docker est installé)

```powershell
docker build -t ladybug-server .
```

```powershell
docker run --rm -p 8080:8080 -e LADYBUG_ACCESS_CODE=<10 caractères ou plus> ladybug-server
```

Puis ouvrir `http://localhost:8080`.

## 5. Les en-têtes de sécurité

Chaque réponse porte `Content-Security-Policy` (tout vient du serveur lui-même), `X-Frame-Options: DENY`, `X-Content-Type-Options: nosniff` et `Referrer-Policy: no-referrer` (le code de session d'une invitation ne fuit pas), et `Strict-Transport-Security` en HTTPS seulement.

Pièges rencontrés :

- PixiJS fabrique ses programmes avec `eval`, que la politique interdit : `stage.ts` importe `pixi.js/unsafe-eval`, la version sans `eval`.
- PixiJS charge ses images dans un worker créé depuis un `blob:` : d'où `worker-src 'self' blob:`.
- Le navigateur intégré de l'application Claude ignore la politique de sécurité : pour la vérifier, utiliser Chrome, et lire les violations avec un écouteur `securitypolicyviolation`.

## 6. Ce que la défense ne couvre pas

Le code est commun à tous : s'il fuit, il se change chez Render, ce qui déconnecte tout le monde. Les essais ratés sont comptés sur tout le serveur (30 par minute) : un inconnu peut le remplir et bloquer l'entrée, sans jamais l'obtenir. Une attaque en masse n'est pas arrêtée. C'est suffisant pour un jeu entre proches. Pour un site ouvert à tous : de vrais comptes (plan W5), et Spring Security y serait à reconsidérer (écarté pour l'instant, 17/12/2026).

## 7. Revue de sécurité avant d'ouvrir (W8e)

- [ ] `LADYBUG_ACCESS_CODE` défini chez l'hébergeur, absent du dépôt
- [ ] ni `LADYBUG_DEBUG` ni `ladybug.debug`
- [ ] le journal de Render montre « Code d'accès refusé » après un mauvais essai, sans le code saisi
- [ ] page, images, sons et `/game` refusés sans le code (essai depuis un navigateur sans cookie)
- [ ] le WebSocket s'ouvre depuis l'adresse publique, avec le code
- [ ] les en-têtes de sécurité sont présents sur l'adresse publique
- [ ] mémoire, processeur et débit mesurés avec 4 ou 5 joueurs
- [ ] droits des images et des sons : voir `doc/images.md` et `doc/sons.md`

## 8. Bilan de la mise en ligne (W8e, 17/12/2026)

Le serveur tourne chez Render (service Docker, branche `develop`, offre gratuite : 512 Mo de mémoire, 0,15 CPU, chemin de santé `/access`). Réglages conseillés à la création : région proche des joueurs (elle ne se change plus ensuite) et déploiement automatique coupé, pour ne pas interrompre les parties à chaque fusion.

Vérifié depuis l'adresse publique :

- page, fichiers du jeu et WebSocket refusés sans le code (redirection vers `/access` ou 401) ;
- en-têtes de sécurité présents, `Strict-Transport-Security` compris (le serveur reconnaît le HTTPS derrière le proxy) ;
- un mauvais code est refusé et écrit dans le journal, sans le code saisi ;
- une partie multijoueur fonctionne avec le code, dans deux onglets.

Mesures, en local, avec la limite de mémoire de Java de Render (`-Xmx332m`, collecteur série) et 3 parties simultanées pendant 3 minutes, joueurs simulés qui se déplacent au hasard :

| Mesure | Résultat |
|---|---|
| mémoire totale du processus | 315 à 342 Mo sur les 512 Mo |
| tas de Java | environ 70 Mo utilisés sur 332 Mo ; données conservées : environ 30 Mo |
| débit sortant, avant W10 | environ 0,3 Mo/s par partie (25 images par seconde, environ 12 Ko chacune) : environ 1 Go par heure et par partie |
| débit sortant, images en différence (W10, mesuré en local le 17/12/2026, 25 s de jeu) | solo : 1,65 Ko par image en moyenne (image complète 12,1 Ko, image en différence 1,4 Ko), 0,04 Mo/s, soit environ 140 Mo par heure ; mode lampe : 1,9 Ko par image, 0,045 Mo/s |
| débit sortant, compressé (en local seulement) | environ 5 Ko/s par partie, soit environ 18 Mo par heure : estimation par `zlib` avec mémoire d'un message à l'autre, comme `permessage-deflate` ; ne vaut pas derrière le proxy de Render (voir ci-dessous) |

Limites de cette mesure :

- Render ne montre pas la mémoire ni le processeur sur l'offre gratuite (courbes réservées aux plans payants) : la mesure vient d'un essai local, pas du service en ligne.
- La compression des messages WebSocket (`permessage-deflate`) est négociée en local avec Chrome, sans réglage : Tomcat la propose et les navigateurs la demandent. **Absente derrière le proxy de Render** : vérifié le 17/12/2026 dans Chrome connecté au service (`ws.extensions` ne contient pas `permessage-deflate`). Le débit réel en ligne est donc le débit brut.
- Le plafond de transfert de l'offre gratuite n'a pas été relevé. Avant W10, une partie envoyait environ 1 Go par heure ; avec les images en différence, environ 140 Mo (étape W10, plan `15b-i26-serveur-web.md`). À remesurer sur le service en ligne après le déploiement.
- Un premier relevé de débit, publié le même jour, était environ 4 fois trop élevé : le script de joueurs simulés relançait sa demande de partie à chaque message d'accueil, et le serveur renvoyait la page du labyrinthe en boucle. La mémoire, mesurée dans les mêmes conditions, est donc une valeur pessimiste.
- La mesure ne couvre pas un grand nombre de joueurs dans une même partie.
