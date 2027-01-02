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
import { describe, expect, it, vi } from 'vitest';

import { NEW_SESSION, type Session } from '../game/session';
import { setLanguage } from '../i18n/language';
import type { TeamMember } from '../protocol/messages';
import { sampleFrame } from '../testing/sample-frame';
import { showHud, type HudElements } from './hud';

setLanguage('fr');

function show(changes: Partial<Session>) {
  const elements = {
    hud: { hidden: false },
    hudLevel: { textContent: '' },
    hudScore: { textContent: '' },
    livesCount: { textContent: '' },
    lives: { replaceChildren: vi.fn(), ariaLabel: '' },
    newLife: () => 'rond',
    newPortrait: (layers: string[]) => `[${layers.join('+')}]`,
  };
  showHud(elements as unknown as HudElements, { ...NEW_SESSION, ...changes });
  return elements;
}

const ladybug = (name: string, leftLifes: number): TeamMember => ({
  ...sampleFrame('IN_GAME').team[0],
  name,
  color: 'BLUE',
  leftLifes,
  countsLives: true,
});

describe('bandeau de la partie', () => {
  it('reste caché tant que la partie n’est pas lancée', () => {
    expect(show({}).hud.hidden).toBe(true);
    expect(show({ status: 'PROGRAM_PRESENTATION' }).hud.hidden).toBe(true);
    expect(show({ status: 'IN_GAME' }).hud.hidden).toBe(false);
  });

  it('écrit le niveau, le score, et un rond par vie', () => {
    const { hudLevel, hudScore, livesCount, lives } = show({ numLevel: 3, score: 1200, team: [ladybug('Ladybug', 2)] });

    expect(hudLevel.textContent).toBe('3');
    expect(hudScore.textContent).toBe('1200');
    expect(livesCount.textContent).toBe('');
    expect(lives.replaceChildren).toHaveBeenCalledWith('rond', 'rond');
  });

  it('écrit le nombre de vies quand il y en a trop', () => {
    const { livesCount, lives } = show({ team: [ladybug('Ladybug', 6)] });

    expect(livesCount.textContent).toBe('6');
    expect(lives.replaceChildren).toHaveBeenCalledWith('rond');
  });

  it('à plusieurs, montre chacun son image et son nombre', () => {
    const { lives } = show({ team: [ladybug('Ladybug', 2), ladybug('Coccinelle', 1)] });

    expect(lives.replaceChildren).toHaveBeenCalledWith('[blue/ladybug-right]', '2', '[blue/ladybug-right]', '1');
  });
});
