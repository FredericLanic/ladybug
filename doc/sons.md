# Provenance des sons

Hors musiques de niveau, jingle de victoire, jingle de début de niveau et musique de l'intro, tous les sons viennent de [Freesound](https://freesound.org), sous licence
**CC0** (domaine public), relevée sur la page de chaque son au moment du
téléchargement (16/12/2026). Une page se retrouve par
`https://freesound.org/s/<numéro>/`.

| Fichier | Numéro | Auteur | Son d'origine | Retouche |
|---|---|---|---|---|
| `ladybug_chomp` | 868712 | BenParamoreAudio | bubble_4 | bouche retouchée |
| `ladybug_eatfruit` | 868712 | BenParamoreAudio | bubble_4 | deux bulles, grave puis aiguë |
| `ladybug_eatghost` | 151234 | owlstorm | gulp-1 | |
| `ladybug_extralife` | 878616 | Qvantor | item-get | |
| `ladybug_death` | 810426 | midge-f | temple-bowl | glissé du haut vers le bas, 1,5 s |
| `ghost_eaten` | 789840 | fartcto | whoosh-short | |
| `ghost_regenerate` | 876169 | Assetsmith | healing-spell-chime | |
| `ghost_scared` | 361143 | SkibkaMusic | Heartbeat FX1 (loop) | aperçu MP3 ; un seul battement (0,47 s), mono, crête à -3 dB |
| `ghost_survivor` | 452379 | steffcaffrey | small-bell-2 | |
| `common_teleport` | 742833 | Sadiquecat | woosh-metal-tea-strainer | graves coupés sous 250 Hz |
| `menu_music` | 223725 | bigcat_smauls | without-a-care-loop | |

## Musiques de niveau

Trois morceaux de **MintoDog**, sous licence **CC0**, pris sur
[OpenGameArt](https://opengameart.org/content/for-racing-game-mintodogs-music)
(01/01/2027). Chacun a une version « Climax », pour le dernier tour.

| Fichiers | Page | Mesures gardées | Vitesses 1 à 4 (battements par minute) |
|---|---|---|---|
| `joyful_jungle_1` à `4` | `/content/joyful-jungle` | 16 | 140, 147, Climax 155, 163 |
| `sky_blue_street_1` à `4` | `/content/sky-blue-street` | 24 | 165, 173, Climax 180, 189 |
| `pure_raceway_1` à `4` | `/content/pure-raceway` | 24 | 160, 168, Climax 175, 184 |

Retouche : mono, vitesses 2 et 4 accélérées de 5 % sans changer la hauteur
(`atempo` de ffmpeg), boucle coupée au début du morceau sur des mesures
entières, la suite fondue dans le début (12 ms).

## Jingle de victoire

`ladybug_intermission` est « Race Finish Best (Jingle) » de **MintoDog**, sous licence **CC0**, pris
sur [OpenGameArt](https://opengameart.org/content/racing-game-finish-jingle) (01/01/2027). Retouche :
mono, silences coupés, puis complété de silence à 5,2 s : la durée règle la pause entre deux niveaux.

## Jingle de début de niveau

`game_begin_level` vient de l'aperçu des jingles de **MintoDog** (`preview2_jingle.ogg`), sous licence **CC0**,
pris sur [OpenGameArt](https://opengameart.org/content/racing-game-finish-jingle) (01/01/2027). Retouche : les 6
premières secondes, mono, fondu à la fin. La durée règle la pause avant le niveau.

## Musique de l'intro

`intro_music` est une composition faite pour Ladybug (01/01/2027), calculée par un script, sans
aucun son d'origine. Mono, -19 dB comme les musiques.

Bureau et Android seulement : le navigateur refuse le son avant un clic ou une touche, donc
l'intro du web reste muette.

## Format et volume

WAV 16 bits, 44,1 kHz. Le volume est égal à l'oreille (pondération A) dans
chaque famille :

| Famille | Niveau | Sons |
|---|---|---|
| Musiques | -19 dB | début de niveau, vie gagnée, mort, menu |
| Actions | -21 dB | gomme, fruit, fantôme mangé, survivant, téléportation |
| Musiques de niveau | -28 dB | les douze boucles, jingle de victoire |
| Fond | -29 dB | régénération |
| Discrets | -36 dB | retour des fantômes |
| Battement | crête -3 dB | fantômes apeurés (son grave, réglé à la crête) |

## Avant d'ajouter un son

Vérifier la licence sur la page du son (CC0 seulement), l'écouter en jeu,
le mettre au niveau de sa famille, puis ajouter sa ligne ici. La durée de la
mort, du début et de la fin de niveau règle le rythme du jeu et les animations.
