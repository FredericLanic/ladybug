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

import type { PadButton } from '../input/gamepad';
import { padControls, type PadPhase } from './pad-controls';

function setUp(phase: PadPhase) {
  const actions = {
    phase: () => phase,
    move: vi.fn(),
    askToQuit: vi.fn(),
    confirmQuit: vi.fn(),
    keepPlaying: vi.fn(),
    navigate: vi.fn(),
    activate: vi.fn(),
    goBack: vi.fn(),
    start: vi.fn(),
    toggleSound: vi.fn(),
    showHelp: vi.fn(),
  };
  return { actions, controls: padControls(actions) };
}

const BUTTONS: PadButton[] = ['A', 'B', 'VIEW', 'MENU', 'UP', 'DOWN', 'LEFT', 'RIGHT'];

/** Les actions déclenchées quand on appuie sur chaque bouton, l'un après l'autre. */
function pressAll(phase: PadPhase) {
  const { actions, controls } = setUp(phase);
  BUTTONS.forEach((button) => controls.pressed(button));
  return Object.entries(actions).flatMap(([name, action]) => ('mock' in action ? action.mock.calls.map((call) => [name, ...call]) : []));
}

describe('rôle de la manette', () => {
  it('répond à la question avec A et B seulement', () => {
    expect(pressAll('question')).toStrictEqual([['confirmQuit'], ['keepPlaying']]);
  });

  it('en partie, demande à quitter et règle le son', () => {
    expect(pressAll('game')).toStrictEqual([['askToQuit'], ['toggleSound']]);
  });

  it('au menu, choisit, valide, revient, lance et montre l’aide', () => {
    expect(pressAll('menu')).toStrictEqual([
      ['navigate', 'UP'],
      ['navigate', 'DOWN'],
      ['navigate', 'LEFT'],
      ['navigate', 'RIGHT'],
      ['activate'],
      ['goBack'],
      ['start'],
      ['showHelp', true],
    ]);
  });

  it('retire l’aide quand ⧉ est relâché, et pas avec un autre bouton', () => {
    const { actions, controls } = setUp('menu');
    controls.released('A');
    expect(actions.showHelp).not.toHaveBeenCalled();
    controls.released('VIEW');
    expect(actions.showHelp).toHaveBeenCalledWith(false);
  });

  it.each([
    ['game', 1, 0],
    ['menu', 0, 1],
    ['question', 0, 0],
  ] as const)('le stick, phase %s', (phase, moves, selections) => {
    const { actions, controls } = setUp(phase);
    controls.pushed('DOWN');
    controls.steered('DOWN');

    expect(actions.move).toHaveBeenCalledTimes(moves);
    expect(actions.navigate).toHaveBeenCalledTimes(selections);
  });
});
