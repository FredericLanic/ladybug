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

import { sampleFrame } from '../testing/sample-frame';
import { describeDebug } from './debug-panel';

describe('panneau debug', () => {
  it('donne la position, l’état et la vitesse de chacun', () => {
    const frame = sampleFrame('IN_GAME');

    const text = describeDebug(frame);

    expect(text).toContain(`${frame.ladybugs[0].name}\n  pos: `);
    expect(text).toContain(`${frame.ghosts[0].name}\n  pos: `);
    expect(text).toContain(`style: ${frame.ghosts[0].moveStyle}`);
    expect(text.startsWith(frame.ladybugs[0].name)).toBe(true);
  });

  it('commence par l’état du tampon de lecture quand il y en a un', () => {
    const text = describeDebug(sampleFrame('IN_GAME'), 'tampon: 2 image(s), pire écart: 63 ms');

    expect(text.split('\n')[0]).toBe('tampon: 2 image(s), pire écart: 63 ms');
  });
});
