/**
 * Les images et les textes gardés d'un dessin à l'autre (« retained mode ») : on les déplace
 * au lieu de les détruire et de les recréer.
 */
import { Container, Sprite, Text, type Texture } from 'pixi.js';

import type { ImageName } from './images';
import type { Label, Picture } from './scene';

export interface Pool<T> {
  show(items: T[]): void;
}

/** Une image par clé : créée à sa première apparition, détruite quand elle disparaît. */
export function spritePool(layer: Container, textures: Record<ImageName, Texture>): Pool<Picture> {
  const sprites = new Map<string, Sprite>();
  // l'ordre de la liste dit qui est devant, même pour une image arrivée après les autres
  layer.sortableChildren = true;
  return {
    show(pictures) {
      const gone = new Set(sprites.keys());
      pictures.forEach((picture, index) => {
        let sprite = sprites.get(picture.key);
        if (!sprite) {
          sprite = new Sprite(textures[picture.image]);
          sprite.anchor.set(0.5);
          sprites.set(picture.key, sprite);
          layer.addChild(sprite);
        }
        gone.delete(picture.key);
        sprite.texture = textures[picture.image];
        sprite.position.set(picture.x, picture.y);
        sprite.rotation = (picture.quarterTurns * Math.PI) / 2;
        sprite.zIndex = index;
        sprite.alpha = picture.alpha ?? 1;
        sprite.scale.set(picture.scale ?? 1);
      });
      for (const key of gone) {
        sprites.get(key)!.destroy();
        sprites.delete(key);
      }
    },
  };
}

/** Les messages de points se ressemblent tous : un texte est repris par le message suivant. */
export function labelPool(layer: Container): Pool<Label> {
  const texts: Text[] = [];
  return {
    show(labels) {
      labels.forEach((label, index) => {
        if (index === texts.length) {
          const text = new Text({ text: label.text, style: { fill: 0xffffff, fontSize: 14, fontWeight: 'bold' } });
          text.anchor.set(0.5);
          texts.push(text);
          layer.addChild(text);
        }
        const text = texts[index];
        text.text = label.text;
        text.position.set(label.x, label.y);
        text.alpha = label.opacity;
        // le texte est blanc : la teinte lui donne sa couleur
        text.tint = label.color;
      });
      texts.splice(labels.length).forEach((text) => text.destroy());
    },
  };
}
