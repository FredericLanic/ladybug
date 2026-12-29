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

import { type LetterName, pressing, topOf } from './letters';
import { distanceInLogo, poseAt, pressAt, ROAD } from './run';
import { END, LADYBUG_ENTERS, LOGO_ENTERED, LOGO_LEFT } from './timeline';

const at = (time: number) => poseAt(time)!;

describe('parcours de Ladybug dans l’intro', () => {
  it('la fait entrer à l’heure', () => {
    expect(poseAt(LADYBUG_ENTERS - 1)).toBeUndefined();
    expect(poseAt(LADYBUG_ENTERS)).toMatchObject({ x: 610, y: 60 });
  });

  it('ne la fait jamais sauter d’un endroit à l’autre', () => {
    let longestStep = 0;
    for (let time = LADYBUG_ENTERS; time < END; time++) {
      longestStep = Math.max(longestStep, Math.hypot(at(time + 1).x - at(time).x, at(time + 1).y - at(time).y));
    }
    expect(longestStep).toBeLessThan(3);
  });

  it('lui fait regarder où elle va', () => {
    expect([1400, 1850, 2000, 2750].map((time) => at(time).heading)).toStrictEqual(['down', 'up', 'left', 'right']);
  });

  it.each<[number, LetterName]>([
    [4230, 'l'],
    [4730, 'k'],
    [5280, 'i'],
    [5790, 'i'],
  ])('à %d ms, enfonce la lettre %s, posée dessus', (time, letter) => {
    const { scale, shift } = pressing(letter, 1);

    expect(pressAt(time)).toStrictEqual({ letter, weight: expect.closeTo(1) });
    expect(at(time).y + at(time).radius).toBeCloseTo(topOf(letter) * scale + shift);
    expect(at(time).flattening).toBeCloseTo(1);
  });

  it('entre deux lettres, vole vers la gauche sans rien enfoncer', () => {
    expect(pressAt(4480)).toBeUndefined();
    expect(at(4480).y).toBeLessThan(at(4180).y - 50);
    expect(at(4480).heading).toBe('left');
  });

  it('finit bouche fermée, en point du « i »', () => {
    const dot = at(6400);

    expect(dot.x).toBeCloseTo(559);
    expect(dot.y + dot.radius).toBeCloseTo(topOf('i'));
    expect(dot).toMatchObject({ mouth: 0, flattening: 0 });
    expect(new Set([5900, 5960, 6020, 6080].map((time) => at(time).mouth)).size).toBe(4);
  });

  it('compte le chemin du logo, et continue après la sortie', () => {
    expect(distanceInLogo(LOGO_ENTERED - 500)).toBe(0);
    expect(distanceInLogo(LOGO_LEFT)).toBeCloseTo(ROAD.length);
    expect(distanceInLogo(LOGO_LEFT + 500)).toBeGreaterThan(ROAD.length);
  });
});

describe('lettres du nom', () => {
  it('le « i » s’écrase sur sa base, les autres s’enfoncent d’un bloc', () => {
    const { scale, shift } = pressing('i', 1);

    expect(818.3 * scale + shift).toBeCloseTo(818.3);
    expect(scale).toBeCloseTo(0.55);
    expect(pressing('l', 1)).toStrictEqual({ scale: 1, shift: 13 });
    expect(pressing('i', 0)).toStrictEqual({ scale: 1, shift: 0 });
  });
});
