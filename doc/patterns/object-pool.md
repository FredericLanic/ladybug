# Object Pool et dessins conservés : réutiliser au lieu de jeter

> Introduit dans Ladybug à l'étape 15b (W4b), dans le front web (`modules/ladybug-web`).

**🟢 L'idée en une image (junior)**

Au restaurant, on lave les assiettes et on les ressort : personne n'en achète des neuves à chaque client. Et pour déplacer un pion sur un plateau, on le fait glisser : on ne le jette pas pour en poser un autre.

**🔵 Dans Ladybug (confirmé)**

*Avant* : à chaque message du serveur (25 par seconde), `stage.ts` détruisait tout ce qui bouge, puis recréait chaque image et chaque texte.

```ts
moving.removeChildren().forEach((child) => child.destroy());
for (const picture of scene.pictures) {
  const sprite = new Sprite(textures[picture.image]); // une image neuve à chaque fois
  layer.addChild(sprite);
}
```

*Après* : [`sprites.ts`](../../modules/ladybug-web/src/render/sprites.ts) garde les images et les textes, et ne fait que les mettre à jour. Cela recouvre deux idées différentes :

- `spritePool` : **un dessin par personnage**, retrouvé par sa clé (`Blinky:body`, `ladybug`, `fruit:3,4`). C'est le principe du « dessin conservé » (*retained mode*), avec une table clé → objet. Le dessin est créé à l'apparition et détruit à la disparition.
- `labelPool` : un vrai **Object Pool**. Les messages de points sont interchangeables, un texte est donc repris pour le message suivant.

```ts
let sprite = sprites.get(picture.key);
if (!sprite) {
  sprite = new Sprite(textures[picture.image]);
  sprites.set(picture.key, sprite);
  layer.addChild(sprite);
}
sprite.position.set(picture.x, picture.y);
```

Le dessin lui-même est lancé par la boucle de PixiJS (`app.ticker`), et non plus par l'arrivée d'un message. C'est une boucle **d'affichage**, à ne pas confondre avec la [`GameLoop`](game-loop.md) du serveur, qui fait avancer la partie.

**🟣 Le recul (senior / vétéran)**

- *Principe* : séparer ce qui change souvent (la position) de ce qui coûte à créer (l'objet graphique, surtout un texte). Cela prépare aussi l'interpolation : pour faire glisser un personnage, on a besoin du même objet d'une image à la suivante.
- *Quand ne pas l'utiliser* : pour des objets légers et rares, créer puis jeter est plus simple et plus sûr.
- *Pièges* : une clé en double fusionne deux personnages ; oublier de détruire les disparus fait grossir la mémoire ; un objet repris garde ses anciens réglages s'ils ne sont pas tous réécrits.
- *Alternative* : tout redessiner sur un `canvas` à chaque image (*immediate mode*), sans rien garder.

**✏️ Exercice**

Les pastilles et les portes sont encore redessinées à chaque message, dans un seul `Graphics`. Quand pourrait-on s'en passer ?
