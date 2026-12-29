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

import type { Ghost, Ladybug } from '../protocol/messages';
import { sampleFrame } from '../testing/sample-frame';
import { rumbleMillis } from './rumble';

const frame = sampleFrame('IN_GAME');
const ladybug: Ladybug = { ...frame.ladybugs[0], name: 'Ladybug', eatenAMegaPoint: false, toBeTeleported: false };
const ghost: Ghost = { ...frame.ghosts[0], name: 'Krok', computed: false, dying: false, toBeTeleported: false };

const withLadybug = (changes: Partial<Ladybug>) => ({ ...frame, ladybugs: [{ ...ladybug, ...changes }], ghosts: [ghost] });
const withGhost = (changes: Partial<Ghost>) => ({ ...frame, ladybugs: [ladybug], ghosts: [{ ...ghost, ...changes }] });

describe('vibrations', () => {
  it.each([
    ['rien ne se passe', withLadybug({}), 'Ladybug', 0],
    ['mon Ladybug mange un gros point', withLadybug({ eatenAMegaPoint: true }), 'Ladybug', 100],
    ['mon Ladybug se téléporte', withLadybug({ toBeTeleported: true }), 'Ladybug', 50],
    ['mon fantôme meurt', withGhost({ dying: true }), 'Krok', 100],
    ['mon fantôme se téléporte', withGhost({ toBeTeleported: true }), 'Krok', 50],
    ['l’ordinateur a repris mon fantôme', withGhost({ dying: true, computed: true }), 'Krok', 0],
    ['c’est le personnage d’un autre', withLadybug({ eatenAMegaPoint: true }), 'Krok', 0],
    ['je regarde', withLadybug({ eatenAMegaPoint: true }), '', 0],
  ])('%s', (_, image, character, expected) => {
    expect(rumbleMillis(image, character)).toBe(expected);
  });
});
