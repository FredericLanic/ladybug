# Raycasting : fabriquer de la 3D avec un simple plan 2D

> Technique classique des jeux « Wolfenstein 3D » (1992) : pas de vraie 3D, on lance un rayon par colonne d'écran. Introduite dans Ladybug avec le prototype de la vue FPS (idée I27, PR #156).

**🟢 L'idée en une image (junior)**

Imaginez que vous êtes dans une pièce, une lampe-torche à la main, les yeux fermés. Pour savoir où sont les murs, vous tendez le bras dans une direction et vous mesurez jusqu'où il va avant de toucher quelque chose. Vous le faites pour 800 directions, de gauche à droite : vous obtenez 800 distances.

Maintenant, dessinez sur l'écran 800 barres verticales, une par direction. **Mur proche = barre haute, mur lointain = barre basse.** Le cerveau y voit un couloir en perspective. C'est tout le raycasting : le labyrinthe de Ladybug reste un plan en 2D, et l'écran n'en est qu'une série de mesures.

```mermaid
flowchart LR
    A[Ladybug<br/>position + direction] --> B[1 rayon<br/>par colonne d'écran]
    B --> C[distance<br/>au premier mur]
    C --> D[hauteur de la barre<br/>= écran ÷ distance]
    D --> E[fantômes et gommes<br/>dessinés par-dessus]
```

**🔵 Dans Ladybug (confirmé)**

Trois classes, dans `engine/view/fps/`, qui ne lisent que le `GameSnapshot` (règle ArchUnit des vues) :

| Classe | Rôle |
|---|---|
| [`RayCaster`](../../src/main/java/com/kycox/game/engine/view/fps/RayCaster.java) | lance **un** rayon et dit où il touche un mur |
| [`FpsRenderer`](../../src/main/java/com/kycox/game/engine/view/fps/FpsRenderer.java) | lance un rayon par colonne, dessine murs, sol, plafond, objets |
| [`FpsCamera`](../../src/main/java/com/kycox/game/engine/view/fps/FpsCamera.java) | tourne la caméra en douceur vers le cap de Ladybug |

*1. Un rayon : l'algorithme DDA.* On ne mesure pas la distance centimètre par centimètre. On saute de frontière de case en frontière de case, et à chaque saut on regarde « y a-t-il un mur ici ? ».

```java
// RayCaster.cast : distance à parcourir pour traverser UNE case entière
var deltaX = dirX == 0 ? Double.POSITIVE_INFINITY : Math.abs(1 / dirX);
// distance jusqu'à la première frontière verticale
var sideX = (dirX < 0 ? originX - cellX : cellX + 1 - originX) * deltaX;
while (true) {
    var movesInX = sideX < sideY;      // la frontière la plus proche gagne
    ...
    if (isBlocked(maze, cellX, cellY, nextX, nextY)) {
        return new Hit(distance, face, wallOffset);
    }
    // sinon : on avance d'une case et on prépare la frontière suivante
}
```

Un rayon traverse rarement plus d'une dizaine de cases : c'est très rapide. Le résultat (`Hit`) contient la **distance**, la **face** touchée (nord, sud, est, ouest, pour varier l'ombrage) et la **position sur le mur** (pour d'éventuelles textures).

Dans Ladybug, les murs sont des **bords de cases** (`borderRight`, `borderUp`…) et pas des cases pleines : `isBlocked` regarde donc les bords des deux cases voisines.

*2. Une colonne : de la distance à la hauteur.*

```java
// FpsRenderer.render
var screenX = 2.0 * (column + 0.5) / width - 1;       // -1 à gauche, +1 à droite
var offset = Math.atan(screenX * halfWidthRatio);      // angle de ce rayon
var hit = RayCaster.cast(maze, cameraX, cameraY, heading + offset);
var distance = hit.distance() * Math.cos(offset);      // distance PERPENDICULAIRE
var wallHeight = height / distance;
```

Deux points importants :
- **Le champ de vision** (`FIELD_OF_VIEW`, 90°) est l'ouverture de l'éventail de rayons. Plus il est large, plus on voit sur les côtés (c'est ce qui a réglé le « je ne vois pas où tourner » du premier essai, avec la minimap).
- **Le `cos(offset)`** corrige l'effet « fish-eye » : sans lui, un mur droit paraîtrait courbé, car les rayons des bords sont plus longs que celui du centre alors que le mur est à la même profondeur.

*3. Les objets (gommes, fantômes).* Ce sont des « sprites » : des dessins plats qui font toujours face à la caméra.
- Leur position à l'écran vient d'une projection : `profondeur = dx·cos + dy·sin`, `côté = −dx·sin + dy·cos`, puis `colonne = (côté / profondeur / tan(FOV/2) + 1) / 2 × largeur`.
- Pour qu'un mur cache un fantôme, le rendu garde la distance de chaque colonne (`wallDistances`) et ne dessine l'objet que là où il est **plus proche** que le mur.
- Les objets sont dessinés du plus loin au plus proche (algorithme du peintre).

*4. La caméra.* `FpsCamera` tourne à 450°/s par le plus court chemin (`Math.IEEEremainder`), le temps lui est donné de l'extérieur pour que le test n'ait pas besoin d'horloge.

*Où est le test ?* [`RayCasterTest`](../../src/test/java/com/kycox/game/engine/view/fps/RayCasterTest.java) calcule à la main dans une pièce de 5 × 5 : depuis le centre, chaque direction cardinale touche un mur à 2,5 cases ; un rayon oblique de pente 0,2 touche à `4,5 × √1,04`. Les maths se vérifient sans fenêtre.

**🟣 Le recul (vétéran)**

- **Ce n'est pas de la vraie 3D.** Pas de pente, pas d'étage, pas de mur penché : le sol est plat et les murs verticaux. En échange, le coût est proportionnel à la **largeur** de l'écran (800 rayons), pas au nombre de murs.
- **Limites actuelles** : portes et zones cachées non gérées par `RayCaster`, pas de textures (couleur unie ombrée selon la distance et la face), pas de brouillard de guerre sur la minimap.
- **Alternatives** : un vrai moteur 3D (libGDX/OpenGL) pour les futurs clients Android et web ; ce dernier pourrait réutiliser exactement les mêmes formules, elles sont indépendantes de Swing. C'est pourquoi `RayCaster` ne touche pas à AWT : il est prêt à rejoindre le cœur sans Spring de l'étape 8.5.
- **Rendu logiciel** : `Graphics2D` dessine une ligne par colonne, assez pour un labyrinthe, trop lent pour de grandes résolutions. Pour aller plus loin : écrire dans un `BufferedImage` pixel par pixel, ou passer au GPU.

**✏️ Exercice (facultatif)**

Dans `FpsRenderer`, retirez le `Math.cos(offset)` et lancez le jeu (F8) face à un mur droit : voyez-vous le mur se courber ? Remettez-le. Bonus : changez `FIELD_OF_VIEW` à 60° puis 120° et observez ce que cela change pour repérer les virages.
