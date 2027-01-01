# Provenance des images et de la police

État au 16/12/2026. Une ligne « à confirmer » ou « à régler » signale un
droit qui n'est **pas** établi : à traiter avant la mise en ligne.

| Élément | Emplacement | Provenance | État |
|---|---|---|---|
| Fruits et bretzel | `images/fruits/` (cœur du jeu) | dessins originaux, produits par `doc/fruits/DessinFruits.java` | réglé (GPL v3) |
| Ladybug et fantômes | `images/ladybug/color/`, `images/ghosts/` ; sources gardées hors du dépôt | dessinés par Frédéric Lanic avec Gimp | réglé (GPL v3) |
| Ladybug avec le logo OX | `modules/ladybug-web/src/assets/ladybug/` (page web, et interface libGDX qui les copie dans son jar) | Ladybug de Frédéric Lanic, composé avec le logo et le relief | à revoir avant le Play Store (marque OXiane) |
| Habillage OXiane | `images/ladybug/skin/OXiane/`, `images/ghosts/color/oxiane.png` | reprend la marque de la société OXiane | réglé : confirmé par Frédéric Lanic (16/12/2026) |
| Décor `584` | `images/level/584/` ; sources gardées hors du dépôt | retouché par Frédéric Lanic à partir d'une image Freepik « premium » : la licence Freepik s'applique encore, elle n'est pas compatible avec la GPL v3 | à régler : vérifier l'abonnement au moment du téléchargement, ou redessiner le décor |
| Décor `492` | `images/level/492/` | confirmé par Frédéric Lanic (16/12/2026) | réglé |
| Décor `redLines` | `images/level/redLines/` | non notée | à confirmer |
| `Teleportation.png` et `empty.png` | racine de `images/` | de Frédéric Lanic | réglé (GPL v3) |
| Police | `fonts/font-pacfont/pac-font.ttf` (bureau) | [PacFont sur dafont](https://www.dafont.com/pacfont.font) | à régler : aucune licence jointe au dépôt |
| Police des textes libGDX et Android | `modules/ladybug-libgdx/src/main/resources/fonts/` | caractères de Droid Sans Bold (Google, livrée avec Android Studio), dessinés par `doc/police/GeneratePolice.java` | réglé : licence Apache 2.0 (inscrite dans le fichier, texte joint dans le même dossier), compatible avec la GPL v3 |
| Anciens fruits | historique Git | retouche d'un visuel Dribbble | retirés du dépôt ; encore visibles dans son historique |

Les sons ont leur propre page : [sons.md](sons.md).

## Avant d'ajouter une image

Ne garder qu'un dessin original ou une image dont la licence autorise la
redistribution dans un dépôt public (CC0 de préférence), puis ajouter sa
ligne ici.
