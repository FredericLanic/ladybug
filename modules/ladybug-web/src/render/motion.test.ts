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
import { describe, expect, it } from 'vitest';

import type { Frame, Position } from '../protocol/messages';
import { sampleFrame } from '../testing/sample-frame';
import { frameAt, isMoving, startMotion } from './motion';

const base = sampleFrame('IN_GAME');
const [ghost] = base.ghosts;

/** Une image où Ladybug et un fantôme sont aux places données. */
function frame(ladybug: Position, other: Position = { x: 96, y: 0 }, changes: Partial<Frame> = {}): Frame {
  return {
    ...base,
    ladybugs: [{ ...base.ladybugs[0], position: ladybug }],
    ghosts: [{ ...ghost, position: other }],
    ...changes,
  };
}

const start = startMotion(null, frame({ x: 0, y: 0 }), 0);
const ladybugAt = (motion: typeof start, now: number) => frameAt(motion, now).ladybugs[0].position;

describe('glissement entre deux images', () => {
  it('fait glisser la lampe avec celui qui la porte', () => {
    const lamps = [{ x: 8, y: 0 }, { x: 500, y: 500 }];
    const motion = startMotion(start, frame({ x: 8, y: 0 }, { x: 96, y: 0 }, { lamps }), 100);

    expect(frameAt(motion, 120).lamps).toStrictEqual([{ x: 4, y: 0 }, { x: 500, y: 500 }]);
  });

  it('fait sauter Ladybug quand elle revient dans la lumière', () => {
    const unseen = startMotion(null, frame({ x: 0, y: 0 }, { x: 96, y: 0 }, { ladybugs: [] }), 0);

    const motion = startMotion(unseen, frame({ x: 8, y: 0 }), 100);

    expect(ladybugAt(motion, 100)).toStrictEqual({ x: 8, y: 0 });
  });

  it('fait glisser chaque Ladybug vers sa propre place', () => {
    const pair = (first: number, second: number) =>
      frame({ x: 0, y: 0 }, undefined, {
        ladybugs: [
          { ...base.ladybugs[0], position: { x: first, y: 0 } },
          { ...base.ladybugs[0], name: 'Paprika', position: { x: second, y: 0 } },
        ],
      });

    const motion = startMotion(startMotion(null, pair(0, 100), 0), pair(8, 92), 100);

    expect(frameAt(motion, 120).ladybugs.map((ladybug) => ladybug.position.x)).toStrictEqual([4, 96]);
  });

  it('montre la première image telle quelle', () => {
    expect(ladybugAt(start, 0)).toStrictEqual({ x: 0, y: 0 });
  });

  it('fait glisser les personnages pendant un battement', () => {
    const motion = startMotion(start, frame({ x: 8, y: 0 }, { x: 96, y: 4 }), 100);

    expect(ladybugAt(motion, 100)).toStrictEqual({ x: 0, y: 0 });
    expect(ladybugAt(motion, 120)).toStrictEqual({ x: 4, y: 0 });
    expect(frameAt(motion, 120).ghosts[0].position).toStrictEqual({ x: 96, y: 2 });
    expect(isMoving(motion, 139)).toBe(true);
    // une image en retard : on attend sur place, sans deviner
    expect(ladybugAt(motion, 500)).toStrictEqual({ x: 8, y: 0 });
    expect(isMoving(motion, 140)).toBe(false);
  });

  it('repart de ce qui est à l’écran quand l’image suivante arrive en avance', () => {
    const first = startMotion(start, frame({ x: 8, y: 0 }), 100);
    const second = startMotion(first, frame({ x: 16, y: 0 }), 120);

    expect(ladybugAt(second, 120)).toStrictEqual({ x: 4, y: 0 });
    expect(ladybugAt(second, 160)).toStrictEqual({ x: 16, y: 0 });
  });

  it.each([
    ['une téléportation', frame({ x: 480, y: 0 })],
    ['un nouveau labyrinthe', frame({ x: 8, y: 0 }, undefined, { layoutVersion: base.layoutVersion + 1 })],
    ['un nouveau niveau', frame({ x: 8, y: 0 }, undefined, { numLevel: base.numLevel + 1 })],
    ['un nouvel écran', frame({ x: 8, y: 0 }, undefined, { status: 'LEVEL_STARTING' })],
  ])('saute net après %s', (_, next) => {
    const motion = startMotion(start, next, 100);

    expect(ladybugAt(motion, 100)).toStrictEqual(next.ladybugs[0].position);
  });

  it('pose directement un fantôme qui sort d’une zone cachée', () => {
    const hidden = startMotion(null, { ...frame({ x: 0, y: 0 }), ghosts: [] }, 0);

    const motion = startMotion(hidden, frame({ x: 0, y: 0 }, { x: 100, y: 0 }), 100);

    expect(frameAt(motion, 100).ghosts[0].position).toStrictEqual({ x: 100, y: 0 });
  });
});
