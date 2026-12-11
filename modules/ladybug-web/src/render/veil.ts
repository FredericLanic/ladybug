/** Le voile du mode lampe : un canvas peint par lamp.ts, posé sur le labyrinthe. */
import { Sprite, Texture, type Container } from 'pixi.js';

import type { Position } from '../protocol/messages';
import { paintVeil } from './lamp';
import { BLOCK_SIZE } from './walls';

export type CanvasFactory = () => HTMLCanvasElement;

/** Le voile couvre aussi les traits des murs qui débordent du labyrinthe. */
const EDGE = 8;

export interface Veil {
  /** observers à null : pas de voile. Les dimensions sont celles du labyrinthe, en pixels. */
  show(observers: Position[] | null, width: number, height: number): void;
}

export function createVeil(layer: Container, createCanvas: CanvasFactory): Veil {
  let veil: { canvas: HTMLCanvasElement; texture: Texture; sprite: Sprite } | null = null;
  return {
    show(observers, width, height) {
      if (observers === null) {
        if (veil) {
          veil.sprite.visible = false;
        }
        return;
      }
      // un nouveau canvas quand la taille du labyrinthe change
      if (!veil || veil.canvas.width !== width + 2 * EDGE || veil.canvas.height !== height + 2 * EDGE) {
        veil?.sprite.destroy({ texture: true, textureSource: true });
        const canvas = createCanvas();
        canvas.width = width + 2 * EDGE;
        canvas.height = height + 2 * EDGE;
        const texture = Texture.from(canvas);
        const sprite = new Sprite(texture);
        sprite.position.set(-EDGE, -EDGE);
        layer.addChild(sprite);
        veil = { canvas, texture, sprite };
      }
      const centres = observers.map(({ x, y }) => ({ x: x + BLOCK_SIZE / 2 + EDGE, y: y + BLOCK_SIZE / 2 + EDGE }));
      paintVeil(veil.canvas.getContext('2d')!, veil.canvas.width, veil.canvas.height, centres);
      veil.texture.source.update();
      veil.sprite.visible = true;
    },
  };
}
