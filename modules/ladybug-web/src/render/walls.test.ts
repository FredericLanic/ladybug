import { describe, expect, it } from 'vitest';

import type { CellShape } from '../protocol/messages';
import { outlineOf, wallStrokes } from './walls';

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

  it('ne double pas l’arrondi d’un mur par le bord droit de la case voisine', () => {
    const wall = { notAccessible: true, borderLeft: true, borderUp: true, borderRight: true, borderDown: true };
    // un mur seul au milieu de 5 × 5, et ses quatre voisines qui portent le bord commun
    const cells = maze(5, 5, {
      12: wall,
      7: { borderDown: true },
      17: { borderUp: true },
      11: { borderRight: true },
      13: { borderLeft: true },
    });

    const strokes = wallStrokes(cells, 5, 5);

    expect(strokes).toContainEqual(arc(120, 120, 180));
    expect(strokes).not.toContainEqual(line(96, 96, 96, 144));
    expect(strokes).not.toContainEqual(line(96, 96, 144, 96));
    expect(outlineOf(cells, 5, 5)[11].borderRight).toBe(false);
    // le labyrinthe reçu n'est pas modifié
    expect(cells[11].borderRight).toBe(true);
  });

  it('retire les bords extérieurs, dessinés à part', () => {
    const all = { borderLeft: true, borderUp: true, borderRight: true, borderDown: true };

    const [first, , , , , , , , last] = outlineOf(maze(3, 3, { 0: all, 8: all }), 3, 3);

    expect(first).toMatchObject({ borderLeft: false, borderUp: false, borderRight: true, borderDown: true });
    expect(last).toMatchObject({ borderLeft: true, borderUp: true, borderRight: false, borderDown: false });
  });
});
