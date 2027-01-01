# Provenance des sons

Tous les sons viennent de [Freesound](https://freesound.org), sous licence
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
| `ladybug_intermission` | 615603 | code_box | tacks-interlude | |
| `game_begin_level` | 456966 | FunWithSound | success-fanfare-trumpets | |
| `game_music_0` à `3` | 280206 | SuzyFox | singing-bowl | quatre rythmes |
| `ghost_eaten` | 789840 | fartcto | whoosh-short | |
| `ghost_regenerate` | 876169 | Assetsmith | healing-spell-chime | |
| `ghost_scared` | 840042 | hotpin7 | bubbles | |
| `ghost_survivor` | 452379 | steffcaffrey | small-bell-2 | |
| `common_teleport` | 742833 | Sadiquecat | woosh-metal-tea-strainer | graves coupés sous 250 Hz |
| `menu_music` | 223725 | bigcat_smauls | without-a-care-loop | |

## Format et volume

WAV 16 bits, 44,1 kHz. Le volume est égal à l'oreille (pondération A) dans
chaque famille :

| Famille | Niveau | Sons |
|---|---|---|
| Musiques | -19 dB | début et fin de niveau, vie gagnée, mort, menu |
| Actions | -21 dB | gomme, fruit, fantôme mangé, survivant, téléportation |
| Fond | -29 dB | musiques de niveau, régénération |
| Discrets | -36 dB | fantômes apeurés, retour des fantômes |

## Avant d'ajouter un son

Vérifier la licence sur la page du son (CC0 seulement), l'écouter en jeu,
le mettre au niveau de sa famille, puis ajouter sa ligne ici. La durée de la
mort, du début et de la fin de niveau règle le rythme du jeu et les animations.
