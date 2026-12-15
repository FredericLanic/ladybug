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

import { portraitOf } from './portrait';

describe('image d’un personnage', () => {
  it('empile le corps, les yeux et le chapeau d’un fantôme', () => {
    expect(portraitOf('Krok', { Krok: 'RED' })).toStrictEqual(['red', 'eyesRight', 'hat']);
  });

  it('montre la coccinelle', () => {
    expect(portraitOf('Ladybug', {})).toStrictEqual(['blue/ladybug-right']);
  });

  it('montre la coccinelle de la couleur choisie, sous son nom', () => {
    const seats = [
      { name: 'Ladybug', color: 'RED', computer: false },
      { name: 'Paprika', color: 'BLUE', computer: false },
    ] as const;

    expect(portraitOf('Ladybug', {}, [...seats])).toStrictEqual(['red/ladybug-right']);
    expect(portraitOf('Paprika', {}, [...seats])).toStrictEqual(['blue/ladybug-right']);
  });

  it('ne montre rien tant que la couleur est inconnue', () => {
    expect(portraitOf('Krok', {})).toStrictEqual([]);
  });
});
