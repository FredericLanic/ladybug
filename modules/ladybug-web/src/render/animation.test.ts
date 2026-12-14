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

import type { Frame } from '../protocol/messages';
import { sampleFrame } from '../testing/sample-frame';
import { agonyStart, newLifeStart, posesAt as posesOf } from './animation';

const posesAt = (now: number, ladybug: Frame['ladybug'], agonySince: number | null) =>
  posesOf(now, ladybug, agonySince, null);

const frame = sampleFrame('IN_GAME');
const alive = { ...frame.ladybug, status: 'NORMAL' as const };
const dying = { ...frame.ladybug, status: 'DYING' as const, agonyDuration: 1520 };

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

  it('déroule l’agonie à partir de son début, puis efface Ladybug', () => {
    // 1520 ms : 38 battements, donc 3 battements (120 ms) par image
    const at = (elapsed: number) => posesAt(1000 + elapsed, dying, 1000).ladybug;

    expect([at(0), at(119), at(120), at(1080)]).toStrictEqual(['ladybug', 'ladybug', 'ladybugUp1', 'ladybugUp9']);
    expect(at(1200)).toBeNull();
  });

  it('retient l’heure du début de l’agonie', () => {
    const inAgony = { ...frame, ladybug: dying };

    expect(agonyStart(null, inAgony, 50)).toBe(50);
    expect(agonyStart(50, inAgony, 90)).toBe(50);
    expect(agonyStart(50, { ...frame, ladybug: alive }, 130)).toBeNull();
  });

  it('fait pulser les portes deux fois par seconde', () => {
    expect([0, 250, 500].map((now) => posesAt(now, alive, null).pulse)).toStrictEqual([0, 1, 0]);
  });

  it('dore les murs par intermittence et fait monter « +1 VIE » après une vie gagnée', () => {
    const at = (elapsed: number) => posesOf(1000 + elapsed, alive, null, 1000).newLife;

    expect(at(0)).toStrictEqual({ golden: true, opacity: 1, rise: 0 });
    expect(at(160)?.golden).toBe(false);
    expect(at(960)).toStrictEqual({ golden: true, opacity: 0.5, rise: 24 });
    expect(at(1920)).toBeNull();
  });

  it('retient l’heure de la dernière vie gagnée', () => {
    const won = { ...frame, ladybug: { ...alive, newLife: true } };

    expect(newLifeStart(null, won, 50)).toBe(50);
    expect(newLifeStart(50, { ...frame, ladybug: alive }, 90)).toBe(50);
  });
});
