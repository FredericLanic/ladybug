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
 * Le mode debug du bureau (touche Entrée) : distance d'attaque et case visée de chaque fantôme,
 * contour des zones cachées. Aucun dessin ici : on rend les formes.
 */
import type { Frame, Layout } from '../protocol/messages';
import type { Segment } from './doors';
import { GHOST_BODIES, type Picture } from './scene';
import { BLOCK_SIZE } from './walls';

/** Les teintes pastel des images des fantômes. */
const GHOST_TINTS = { CYAN: 0x81d5d2, ORANGE: 0xf1bf77, PINK: 0xe9c3f0, RED: 0xf47176 } as const;
const DASH = 6;
/** Le petit fantôme posé sur la case visée fait une demi-case ; son image fait 46 pixels. */
const MINI_SCALE = BLOCK_SIZE / 2 / 46;
const MINI_ALPHA = 0.75;

export interface Circle {
  x: number;
  y: number;
  radius: number;
}

export interface DebugShapes {
  /** La distance d'attaque de chaque fantôme. */
  circles: Circle[];
  /** Un pointillé de chaque fantôme à la case qu'il vise. */
  lines: { color: number; dashes: Segment[] }[];
  targets: Picture[];
  /** Le coin haut-gauche des cases cachées ; vide si le serveur n'autorise pas le debug. */
  hidden: { x: number; y: number }[];
}

function dashed(x1: number, y1: number, x2: number, y2: number): Segment[] {
  const length = Math.hypot(x2 - x1, y2 - y1);
  const dashes: Segment[] = [];
  for (let from = 0; from < length; from += 2 * DASH) {
    const at = (far: number): [number, number] => [x1 + ((x2 - x1) * far) / length, y1 + ((y2 - y1) * far) / length];
    dashes.push([...at(from), ...at(Math.min(from + DASH, length))]);
  }
  return dashes;
}

export function debugShapes(layout: Layout, frame: Frame): DebugShapes {
  const shapes: DebugShapes = {
    circles: [],
    lines: [],
    targets: [],
    hidden: layout.debugHiddenCells.map(({ x, y }) => ({ x: x * BLOCK_SIZE, y: y * BLOCK_SIZE })),
  };
  for (const ghost of frame.ghosts) {
    const x = ghost.position.x + BLOCK_SIZE / 2;
    const y = ghost.position.y + BLOCK_SIZE / 2;
    if (ghost.maximumAttackDist > 0) {
      shapes.circles.push({ x, y, radius: ghost.maximumAttackDist });
    }
    if (ghost.target) {
      const toX = ghost.target.x * BLOCK_SIZE + BLOCK_SIZE / 2;
      const toY = ghost.target.y * BLOCK_SIZE + BLOCK_SIZE / 2;
      shapes.lines.push({ color: GHOST_TINTS[ghost.color], dashes: dashed(x, y, toX, toY) });
      shapes.targets.push({
        key: `${ghost.name}:target`,
        image: GHOST_BODIES[ghost.color],
        x: toX,
        y: toY,
        quarterTurns: 0,
        alpha: MINI_ALPHA,
        scale: MINI_SCALE,
      });
    }
  }
  return shapes;
}
