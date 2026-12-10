import { describe, expect, it } from 'vitest';

import type { CellShape } from '../protocol/messages';
import { wallStrokes } from './walls';

const empty: CellShape = {
  borderLeft: false,
  borderUp: false,
  borderRight: false,
  borderDown: false,
  notAccessible: false,
  ghostReviver: false,
  teleportation: false,
};

/** Un labyrinthe vide, avec les cases données (rang « ligne × colonnes + colonne »). */
function maze(columns: number, rows: number, walls: Record<number, Partial<CellShape>> = {}): CellShape[] {
  return Array.from({ length: columns * rows }, (_, index) => ({ ...empty, ...walls[index] }));
}

const line = (x1: number, y1: number, x2: number, y2: number) => ({ kind: 'line', x1, y1, x2, y2 });
const arc = (x: number, y: number, start: number) => ({ kind: 'arc', x, y, radius: 24, start, end: start + 90 });

describe('murs en traits', () => {
  it('ferme le tour d’un labyrinthe vide par des côtés et des coins arrondis', () => {
    const strokes = wallStrokes(maze(3, 3), 3, 3);

    expect(strokes).toContainEqual(line(0, 48, 0, 96));
    expect(strokes).toContainEqual(line(48, 0, 96, 0));
    expect(strokes).toContainEqual(line(144, 48, 144, 96));
    expect(strokes).toContainEqual(line(48, 144, 96, 144));
    expect(strokes).toContainEqual(arc(24, 24, 180));
    expect(strokes).toContainEqual(arc(120, 24, 270));
    expect(strokes).toContainEqual(arc(24, 120, 90));
    expect(strokes).toContainEqual(arc(120, 120, 0));
  });

  it('dessine un mur seul au milieu, côté par côté', () => {
    const around = wallStrokes(maze(3, 3), 3, 3).length;
    const strokes = wallStrokes(maze(3, 3, { 4: { borderLeft: true } }), 3, 3);

    expect(strokes).toHaveLength(around + 1);
    expect(strokes).toContainEqual(line(48, 48, 48, 96));
  });

  it('arrondit le coin d’une case et prolonge le mur vers les voisines', () => {
    const walls = { borderLeft: true, borderUp: true, borderRight: true, borderDown: true };
    // la case du milieu et ses huit voisines portent tous leurs murs : toutes les règles servent
    const full = maze(5, 5, Object.fromEntries(Array.from({ length: 25 }, (_, index) => [index, walls])));

    const strokes = wallStrokes(full, 5, 5);

    expect(strokes).toContainEqual(arc(120, 120, 180));
    expect(strokes).toContainEqual(line(120, 96, 144, 96));
    expect(strokes).toContainEqual(line(96, 120, 96, 144));
  });
});
