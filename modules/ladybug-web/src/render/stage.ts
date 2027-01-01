/**
  Copyright (C) 2026  Frédéric Lanic frederic.lanic@outlook.fr

  This program is free software: you can redistribute it and/or modify
  it under the terms of the GNU General Public License as published by
  the Free Software Foundation, either version 3 of the License, or
  any later version.

  This program is distributed in the hope that it will be useful,
  but WITHOUT ANY WARRANTY; without even the implied warranty of
  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
  GNU General Public License for more details.

  You should have received a copy of the GNU General Public License
  along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
/**
 * Le dessin avec PixiJS : les murs une fois par labyrinthe, le reste à chaque image du serveur.
 * Les messages ne font que noter ce qui est arrivé ; c'est la boucle de PixiJS qui dessine
 * (pattern « Game Loop »). Entre deux images du serveur, les personnages glissent (motion.ts).
 */
import { t } from '../i18n/language';
import { Application, Assets, Container, Graphics, type Texture } from 'pixi.js';
// PixiJS fabrique sinon ses programmes avec eval, que la politique de sécurité du serveur interdit
import 'pixi.js/unsafe-eval';

import type { Frame, Layout } from '../protocol/messages';
import { agonyStarts, newLifeStart, posesAt } from './animation';
import { debugShapes, type DebugShapes } from './debug';
import { toGold } from './gold';
import { IMAGES, type ImageName } from './images';
import { frameAt, isMoving, startMotion, type Motion } from './motion';
import { buildScene, shownCells, type Scene } from './scene';
import { labelPool, spritePool } from './sprites';
import { createVeil, type CanvasFactory } from './veil';
import { BLOCK_SIZE, wallStrokes, type Stroke } from './walls';

export interface Screen {
  /** Dessine un message ; `at` est l'heure prévue de son affichage (maintenant par défaut). */
  draw(message: Layout | Frame, at?: number): void;
  setDebug(on: boolean): void;
}

/** Les traits épais des murs débordent du labyrinthe. */
const MARGIN = 8;

/** Les quatre couches du tube (MazeTheme.tubeLayers, trait de 2, murs #2121FF). */
const TUBE = [
  { color: 0x0a0a4d, width: 8, offset: 0 },
  { color: 0x2121ff, width: 6, offset: 0 },
  { color: 0x6464ff, width: 3, offset: 0 },
  { color: 0xd3d3ff, width: 1, offset: 1 },
];

/** Couleur des portes en rendu en traits : les murs tirés vers le violet. */
const DOOR_COLOR = 0x852bff;
/** En murs « tube », le trait du mur est large : on efface large et on pointille épais. */
const DOOR_ERASER = 10;
const DOOR_LINE = 4;

function wallsOf(strokes: Stroke[], golden: boolean): Container {
  const walls = new Container();
  for (const { color, width, offset } of TUBE) {
    const layer = new Graphics();
    for (const stroke of strokes) {
      if (stroke.kind === 'line') {
        layer.moveTo(stroke.x1, stroke.y1).lineTo(stroke.x2, stroke.y2);
      } else {
        const start = (stroke.start * Math.PI) / 180;
        layer
          .moveTo(stroke.x + stroke.radius * Math.cos(start), stroke.y + stroke.radius * Math.sin(start))
          .arc(stroke.x, stroke.y, stroke.radius, start, (stroke.end * Math.PI) / 180);
      }
    }
    layer.stroke({ color: golden ? toGold(color) : color, width, cap: 'square' });
    layer.position.set(-offset, -offset);
    walls.addChild(layer);
  }
  return walls;
}

/** `fresh` : une image du serveur est arrivée, les portes et les pastilles sont à refaire. */
type Paint = (scene: Scene, fresh: boolean, width: number, height: number, debug: DebugShapes | null) => void;

/** Les formes du mode debug, par-dessus le voile de la lampe. */
function paintDebug(layer: Graphics, debug: DebugShapes): void {
  for (const { x, y } of debug.hidden) {
    layer.rect(x + 0.5, y + 0.5, BLOCK_SIZE - 1, BLOCK_SIZE - 1).stroke({ color: 0xff0000, width: 1 });
  }
  for (const { x, y, radius } of debug.circles) {
    layer.circle(x, y, radius).stroke({ color: 0xff0000, width: 1 });
  }
  for (const { color, dashes } of debug.lines) {
    for (const [x1, y1, x2, y2] of dashes) {
      layer.moveTo(x1, y1).lineTo(x2, y2);
    }
    layer.stroke({ color, width: 2 });
  }
}

/** Les calques de ce qui bouge, du fond vers le devant. */
function movingLayers(parent: Container, textures: Record<ImageName, Texture>, createCanvas: CanvasFactory): Paint {
  const floorLayer = new Container();
  const flat = new Graphics();
  const veilLayer = new Container();
  const pictureLayer = new Container();
  const labelLayer = new Container();
  const overlay = new Graphics();
  const targetLayer = new Container();
  parent.addChild(floorLayer, flat, veilLayer, pictureLayer, labelLayer, overlay, targetLayer);
  const targets = spritePool(targetLayer, textures);
  const veil = createVeil(veilLayer, createCanvas);
  const floor = spritePool(floorLayer, textures);
  const pictures = spritePool(pictureLayer, textures);
  const labels = labelPool(labelLayer);
  return (scene, fresh, width, height, debug) => {
    if (fresh) {
      overlay.clear();
      if (debug) {
        paintDebug(overlay, debug);
      }
      targets.show(debug?.targets ?? []);
      floor.show(scene.floor);
      flat.clear();
      for (const door of scene.doors) {
        if (door.erase) {
          const [x1, y1, x2, y2] = door.erase;
          flat.moveTo(x1, y1).lineTo(x2, y2).stroke({ color: 0x000000, width: DOOR_ERASER });
        }
        for (const [x1, y1, x2, y2] of door.dashes) {
          flat.moveTo(x1, y1).lineTo(x2, y2);
        }
        flat.stroke({ color: DOOR_COLOR, width: DOOR_LINE, alpha: door.alpha });
      }
      for (const dot of scene.dots) {
        flat.circle(dot.x, dot.y, dot.radius).fill(dot.color);
      }
    }
    veil.show(scene.observers, width, height);
    pictures.show(scene.pictures);
    labels.show(scene.labels);
  };
}

async function loadTextures(): Promise<Record<ImageName, Texture>> {
  const names = Object.keys(IMAGES) as ImageName[];
  const textures = await Promise.all(
    names.map(async (name) => {
      // PixiJS ne reconnaît pas le .gif du logo, et rend alors null sans erreur
      const texture = await Assets.load<Texture>({ src: IMAGES[name], parser: 'texture' });
      if (!texture) {
        throw new Error(`image illisible : ${name}`);
      }
      return texture;
    }),
  );
  return Object.fromEntries(names.map((name, index) => [name, textures[index]])) as Record<ImageName, Texture>;
}

/**
 * Prépare le dessin dans l'élément donné. Les images du serveur arrivées avant la fin du
 * chargement ne sont pas perdues : la dernière est dessinée dès que tout est prêt.
 */
export function createStage(
  host: Pick<HTMLElement, 'appendChild' | 'parentElement'>,
  failed: (reason: string) => void,
  now: () => number = () => performance.now(),
  createCanvas: CanvasFactory = () => document.createElement('canvas'),
): Screen {
  let layout: Layout | null = null;
  let motion: Motion | null = null;
  let agonySince = new Map<string, number>();
  let newLifeSince: number | null = null;
  let ready: { app: Application; paint: Paint } | null = null;
  // quelque chose est arrivé depuis le dernier dessin
  let changed = false;
  // les personnages n'ont pas fini de glisser
  let gliding = false;
  let debugOn = false;
  const world = new Container();
  const walls = new Container();
  const moving = new Container();
  // ce qui a servi à dessiner les murs : ils ne sont refaits que si cela change
  let drawn = '';

  const render = () => {
    // une image d'un autre labyrinthe attend que le sien soit arrivé
    if (!ready || !layout || !motion || motion.target.layoutVersion !== layout.layoutVersion) {
      return;
    }
    const time = now();
    const frame = frameAt(motion, time);
    const fresh = changed;
    changed = false;
    gliding = isMoving(motion, time);
    const { nbrBlocksByLine: columns, nbrLines: rows } = layout;
    const scene = buildScene(layout, frame, posesAt(time, frame.ladybugs, agonySince, newLifeSince));
    const width = columns * BLOCK_SIZE;
    const height = rows * BLOCK_SIZE;
    const revealed = [...frame.revealedWalls, ...frame.revealedCells]
      .map((cell) => `${cell.coordinate.x},${cell.coordinate.y}`)
      .join(' ');
    const key = `${layout.layoutVersion}:${scene.golden}:${revealed}`;
    if (key !== drawn) {
      drawn = key;
      ready.app.renderer.resize(width + 2 * MARGIN, height + 2 * MARGIN);
      // les mesures du dessin, en points, pour la page : la largeur donne l'échelle (cadre du bandeau,
      // textes du milieu), la hauteur des cases la taille de ces textes
      host.parentElement?.style.setProperty('--maze-points', String(width + 2 * MARGIN));
      host.parentElement?.style.setProperty('--maze-height', String(height));
      walls.removeChildren().forEach((child) => child.destroy({ children: true, context: true }));
      walls.addChild(wallsOf(wallStrokes(shownCells(layout, frame), columns, rows), scene.golden));
    }
    ready.paint(scene, fresh, width, height, debugOn ? debugShapes(layout, frame) : null);
  };

  const start = async () => {
    const app = new Application();
    await app.init({ width: BLOCK_SIZE, height: BLOCK_SIZE, background: 0x000000, antialias: true });
    const textures = await loadTextures();
    world.position.set(MARGIN, MARGIN);
    world.addChild(walls, moving);
    app.stage.addChild(world);
    host.appendChild(app.canvas);
    ready = { app, paint: movingLayers(moving, textures, createCanvas) };
    app.ticker.add(() => {
      if (changed || gliding) {
        render();
      }
    });
  };

  start().catch((error: unknown) => failed(t('drawingFailed', String(error))));

  return {
    setDebug(on) {
      debugOn = on;
      changed = true;
    },
    draw(message, at) {
      if (message.type === 'layout') {
        layout = message;
        // même numéro après un redémarrage du serveur : les murs sont refaits
        drawn = '';
      } else {
        // le glissement part de l'heure prévue par le tampon : régulier même si le coup d'œil tarde
        const time = at ?? now();
        motion = startMotion(motion, message, time);
        agonySince = agonyStarts(agonySince, message, time);
        newLifeSince = newLifeStart(newLifeSince, message, time);
      }
      changed = true;
    },
  };
}
