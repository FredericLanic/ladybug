import { describe, expect, it } from 'vitest';

import type { CellShape, Door } from '../protocol/messages';
import { doorFaces } from './doors';

const free: CellShape = {
  borderLeft: false,
  borderUp: false,
  borderRight: false,
  borderDown: false,
  notAccessible: false,
  ghostReviver: false,
  teleportation: false,
};
const wall = { ...free, notAccessible: true };

/** 3 × 3 cases, la porte au milieu ; « # » est un mur. */
const maze = (drawing: string) => [...drawing].map((char) => (char === '#' ? wall : free));
const door = (changes: Partial<Door> = {}): Door => ({ cell: { x: 1, y: 1 }, openness: 0, approached: false, ...changes });
const faces = (drawing: string, changes?: Partial<Door>, pulse = 0) => doorFaces(maze(drawing), 3, 3, [door(changes)], pulse);

describe('portes en pointillé', () => {
  it('pointille les côtés gauche et droit d’un passage horizontal', () => {
    const [left, right] = faces('###...###');

    expect(left.erase).toBeNull();
    expect(left.dashes).toStrictEqual([
      [48, 52, 48, 58],
      [48, 63, 48, 69],
      [48, 74, 48, 80],
      [48, 85, 48, 91],
    ]);
    expect(right.erase).toStrictEqual([96, 52, 96, 92]);
    expect(right.alpha).toBeCloseTo(190 / 255);
  });

  it('pointille le haut et le bas d’un passage vertical', () => {
    const [top, bottom] = faces('#.##.##.#');

    expect(top.dashes[0]).toStrictEqual([52, 48, 58, 48]);
    expect(bottom.erase).toStrictEqual([52, 96, 92, 96]);
  });

  it('ne dessine pas la face qui donne sur une case cachée', () => {
    expect(faces('####..###')).toHaveLength(1);
  });

  it('pulse quand la porte est approchée', () => {
    expect(faces('###...###', { approached: true }, 1)[0].alpha).toBe(1);
    expect(faces('###...###', { approached: false }, 1)[0].alpha).toBeCloseTo(190 / 255);
  });

  it('pâlit en s’ouvrant, puis disparaît à moitié ouverte', () => {
    expect(faces('###...###', { openness: 0.4 })[0].alpha).toBeCloseTo((190 * 0.6) / 255);
    expect(faces('###...###', { openness: 0.5 })).toStrictEqual([]);
  });

  it('traite le bord du labyrinthe comme un mur', () => {
    const edge = doorFaces(maze('.........'), 3, 3, [door({ cell: { x: 0, y: 0 } })], 0);

    expect(edge).toHaveLength(1);
  });
});
