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

import { measure } from './path';

describe('tracé mesuré', () => {
  it('suit des droites', () => {
    const path = measure('M0 0 H10 V20 L10 30');

    expect(path.length).toBe(40);
    expect(path.start).toStrictEqual({ x: 0, y: 0 });
    expect(path.pointAt(4)).toStrictEqual({ x: 4, y: 0 });
    expect(path.pointAt(15)).toStrictEqual({ x: 10, y: 5 });
  });

  it('reste au bout du chemin, avant le départ comme après l’arrivée', () => {
    const path = measure('M1 2 H11');

    expect(path.pointAt(-5)).toStrictEqual({ x: 1, y: 2 });
    expect(path.pointAt(50)).toStrictEqual({ x: 11, y: 2 });
  });

  it('suit les courbes, à une ou deux poignées', () => {
    // un quart de cercle de rayon 100
    expect(measure('M100 0 C100 55.23 55.23 100 0 100').length).toBeCloseTo(157.1, 0);
    const bow = measure('M0 0 Q50 100 100 0');
    expect(bow.bottom).toBeCloseTo(50);
    expect(bow.pointAt(bow.length / 2).x).toBeCloseTo(50);
  });

  it('ferme le contour, et donne son haut et son bas', () => {
    const square = measure('M0 5 H10 V15 H0 Z');

    expect(square.length).toBe(40);
    expect(square.top).toBe(5);
    expect(square.bottom).toBe(15);
  });

  it('dit à quelle distance on passe au plus près d’un point', () => {
    const path = measure('M0 0 H10 V20');

    expect(path.distanceNearestTo({ x: 12, y: -1 })).toBe(10);
    expect(path.distanceNearestTo({ x: -3, y: 0 })).toBe(0);
  });

  it('refuse une commande inconnue', () => {
    expect(() => measure('M0 0 A5 5')).toThrow('Commande de tracé inconnue : A');
  });
});
