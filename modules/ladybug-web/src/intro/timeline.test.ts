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

import { bladeSize, darkness, END, halvesGap, isOver, wordsGap } from './timeline';

describe('déroulé de l’intro', () => {
  it('assemble le logo, puis le nom', () => {
    expect(halvesGap(0)).toBe(1300);
    expect(halvesGap(600)).toBe(0);
    expect(halvesGap(725)).toBeCloseTo(16);
    expect(halvesGap(900)).toBeCloseTo(0);
    expect(bladeSize(650)).toBe(0);
    expect(bladeSize(950)).toBe(1);
    expect(wordsGap(700)).toBe(1300);
    expect(wordsGap(1250)).toBe(0);
  });

  it('finit dans le noir', () => {
    expect(darkness(END - 400)).toBe(0);
    expect(darkness(END - 200)).toBeCloseTo(0.5);
    expect(darkness(END)).toBe(1);
    expect(isOver(END - 1)).toBe(false);
    expect(isOver(END)).toBe(true);
  });
});
