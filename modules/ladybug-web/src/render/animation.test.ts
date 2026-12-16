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

import type { Frame, Ladybug } from '../protocol/messages';
import { sampleFrame } from '../testing/sample-frame';
import { agonyStarts, newLifeStart, posesAt as posesOf } from './animation';

const since = (start: number | null) => new Map(start === null ? [] : [['Cox', start]]);
const posesAt = (now: number, ladybug: Ladybug, agonySince: number | null) => {
  const poses = posesOf(now, [ladybug], since(agonySince), null);
  return { ...poses, ladybug: poses.ladybugs.Cox };
};

const frame = sampleFrame('IN_GAME');
const alive = { ...frame.ladybugs[0], status: 'NORMAL' as const };
const dying = { ...frame.ladybugs[0], status: 'DYING' as const, agonyDuration: 1520 };

/** Une image dont l'équipe est faite de ces Ladybug. */
const team = (...ladybugs: Ladybug[]): Frame => ({ ...frame, ladybugs, team: ladybugs });

describe('animations', () => {
  it('ouvre et referme la bouche de Ladybug, une image toutes les 120 ms', () => {
    const shown = [0, 120, 240, 360, 480, 600].map((now) => posesAt(now, alive, null).ladybug);

    expect(shown).toStrictEqual(['ladybug', 'ladybugUp1', 'ladybugUp2', 'ladybugUp1', 'ladybug', 'ladybug']);
  });

  it('fait alterner la couleur et le gris des fantômes qui clignotent', () => {
    expect([0, 119, 120, 240].map((now) => posesAt(now, alive, null).flashGrey)).toStrictEqual([
      false,
      false,
      true,
      false,
    ]);
  });

  it.each([1520, 3040])('répartit les dix images de l’agonie sur les %i ms du son, puis efface Ladybug', (duration) => {
    const at = (elapsed: number) => posesAt(1000 + elapsed, { ...dying, agonyDuration: duration }, 1000).ladybug;
    const step = duration / 10;

    expect([at(0), at(step - 1), at(step), at(duration - 1)]).toStrictEqual(['ladybug', 'ladybug', 'ladybugUp1', 'ladybugUp9']);
    expect(at(duration)).toBeNull();
  });

  it('retient l’heure du début de l’agonie', () => {
    const started = agonyStarts(new Map(), team(dying), 50);

    expect(started).toStrictEqual(since(50));
    expect(agonyStarts(started, team(dying), 90)).toStrictEqual(since(50));
    expect(agonyStarts(started, team(alive), 130)).toStrictEqual(since(null));
  });

  it('donne à chaque Ladybug sa propre pose', () => {
    const other = { ...alive, name: 'Paprika' };

    const poses = posesOf(1000 + 160, [dying, other], since(1000), null).ladybugs;

    expect(poses).toStrictEqual({ Cox: 'ladybugUp1', Paprika: 'ladybug' });
  });

  it('fait pulser les portes deux fois par seconde', () => {
    expect([0, 250, 500].map((now) => posesAt(now, alive, null).pulse)).toStrictEqual([0, 1, 0]);
  });

  it('dore les murs par intermittence et fait monter « +1 VIE » après une vie gagnée', () => {
    const at = (elapsed: number) => posesOf(1000 + elapsed, [alive], since(null), 1000).newLife;

    expect(at(0)).toStrictEqual({ golden: true, opacity: 1, rise: 0 });
    expect(at(160)?.golden).toBe(false);
    expect(at(960)).toStrictEqual({ golden: true, opacity: 0.5, rise: 24 });
    expect(at(1920)).toBeNull();
  });

  it('retient l’heure de la dernière vie gagnée', () => {
    const won = team({ ...alive, newLife: true });

    expect(newLifeStart(null, won, 50)).toBe(50);
    expect(newLifeStart(50, team(alive), 90)).toBe(50);
  });
});
