# Format d'un fichier de niveau

Un niveau est un fichier texte `levels/<nom>.txt` (étape 7). Il se lit et se modifie à la main.
Le jeu cherche d'abord dans `levels/` à côté du jar, puis dans le jar (classpath) : un fichier déposé
à côté du jar remplace celui du jar sans recompiler.

Le fichier a **deux parties** séparées par une ligne `---` : un en-tête, puis la grille.

```
name: Niveau d'exemple
start: 1,1
regen: 7,1
teleport: 0,3 <-> 8,3
slide: 4,3|4,4
hidden: 4,4-4,4
---
#########
#...o...#
#.#####.#
.........
####.####
#########
```

## En-tête

Une ligne `clé: valeur` par information. Les lignes vides sont ignorées.

| Clé | Rôle | Obligatoire | Répétable |
|---|---|---|---|
| `name` | Nom du niveau (sinon : nom du fichier) | non | non |
| `start` | Case de départ de Ladybug, `x,y` | oui | non |
| `regen` | Case de régénération des fantômes, `x,y` | oui | non |
| `megagums` | Nombre de méga-gommes tirées au hasard à chaque partie, en plus des `o` de la grille (0 si absent) | non | non |
| `teleport` | Paire de téléporteurs, `x,y <-> x,y` (écrite une fois, valable dans les deux sens) | non | oui |
| `slide` | Mur glissant : l'arête entre deux cases voisines, `x,y\|x,y` | non | oui |
| `hidden` | Zone cachée : un couloir, du coin au coin, `x,y-x,y` | non | oui |
| `door` | Porte, `x,y` : la case est écrite `#` dans la grille (fermée au départ) | non | oui |

Les coordonnées commencent à **0** (case en haut à gauche = `0,0`), `x` vers la droite, `y` vers le bas.

## Grille

Une ligne de texte par rangée, toutes de la **même longueur**.

| Caractère | Sens |
|---|---|
| `#` | mur |
| `.` | case libre avec une gomme |
| `o` | case libre avec une méga-gomme |
| espace | case libre sans gomme |

## Règles de jeu (contrôlées par `LevelValidator`)

- Les départs sont sur une case libre, hors zone cachée.
- Il y a assez de cases à gomme simple (`.`), hors zone cachée, pour placer les `megagums` tirées au hasard.
- Chaque extrémité de téléporteur est au bord de la grille, sur une case libre, et n'est utilisée qu'une fois.
- Une zone cachée est un couloir (une case de large) sans mur à l'intérieur.
- Un mur glissant sépare deux cases libres, dont l'une au moins est dans une zone cachée.
- Il y a au moins une gomme hors zone cachée, et toutes celles-là sont atteignables depuis le départ
  **murs glissants fermés** : un mur glissant n'est jamais obligatoire pour finir le niveau
  (les gommes cachées sont un bonus).
- Les fantômes rejoignent Ladybug depuis leur régénération, murs fermés.
- Une case cachée n'est jamais atteignable murs fermés, et l'est toujours murs ouverts.
- Une porte est dans la grille, écrite `#`, donnée une seule fois, et sépare deux cases libres
  (à gauche et à droite, ou au-dessus et en dessous).
- Une zone fermée derrière une porte (coupée du départ de Ladybug) est un **labyrinthe** : des couloirs
  d'une case de large, sans carré de 2×2 cases libres. Ses gommes sont un bonus, comme les gommes cachées.

## Portes (étape 7 bis.1)

Une porte sert de **raccourci secret** dans un mur (`########P########`) ou ferme une **zone-labyrinthe**.
Elle s'ouvre quand un personnage qui en a le pouvoir est à 1,75 case ou moins à vol d'oiseau (les murs ne comptent pas),
et se referme quand il s'éloigne, une fois la case libre. Ouverte, tout le monde peut la franchir.
Entre 1,75 et 2,5 cases, la porte **clignote** (environ 2 fois par seconde) pour signaler qu'elle existe ;
plus loin, elle reste discrète.

Qui a le pouvoir dépend du niveau (`DoorPowerPolicy`, réglable dans `application-context.xml`) :
personne avant le niveau 4, Ladybug seule du niveau 4 au niveau 8, puis Ladybug et des fantômes
tirés au sort (un à partir du niveau 9, un de plus tous les 3 niveaux).

Exemple, un raccourci secret au milieu d'un mur (la porte `4,2` est le `#` du centre de la 3ᵉ ligne ;
sans elle, on fait le tour par les côtés) :

```
name: raccourci
start: 1,1
regen: 7,1
door: 4,2
---
#########
#.......#
#.#####.#
#.......#
#########
```

## Zones cachées et cachettes (chemins cachés)

Une zone `hidden` est **invisible de l'extérieur**, même sans mode lampe : elle est dessinée comme des murs pleins
(sans gomme, sans fantôme). Elle ne se révèle que dans un cercle autour d'un personnage qui s'y trouve (ou qui
est à la porte), de `hiddenZoneRadius` cases (1 par défaut, `Perception`). Ses gommes sont un **bonus** : elles ne
comptent ni dans le pourcentage ni dans la fin du niveau. On y entre par une porte (`door`), jamais autrement.

Le générateur peut en créer, avec deux réglages (0 par défaut) :

- `secretDoors` : des raccourcis secrets, une porte dans un couloir fermé entre deux couloirs ;
- `hiddenPockets` : des **cachettes**, une case cachée au centre d'un bloc de mur, avec une gomme cachée et une porte.

Chaque tirage est posé avec son symétrique gauche-droite. Dans le jeu, les réglages se donnent par
`-Dladybug.generator.secretDoors=N` et `-Dladybug.generator.hiddenPockets=N` (voir `outils-et-options.md`).

## Dans le code

`LevelParser` lit le texte, `LevelValidator` vérifie les règles, `LevelLoader` cherche le fichier
(dossier courant puis classpath) et enchaîne les deux ; le résultat est un `LevelFile`
(`com.kycox.game.constant.level.file`). Les messages d'erreur sont en français, avec la ligne fautive.
