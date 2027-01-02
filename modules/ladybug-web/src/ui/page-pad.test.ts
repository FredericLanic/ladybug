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

import { NEW_SESSION } from '../game/session';
import { fakePad } from '../testing/fake-pad';
import { plugPagePad } from './page-pad';

function setUp({ roomHidden = false, inOwnGame = false } = {}) {
  const pad = fakePad();
  const elements = {
    reachable: () => [],
    padHelp: { hidden: true },
    mute: { click: vi.fn() },
    room: { hidden: roomHidden },
    start: { disabled: false },
    character: {},
  };
  const question = { isOpen: () => false, ask: vi.fn(), dismiss: vi.fn(), confirm: vi.fn() };
  const game = {
    session: () => NEW_SESSION,
    inOwnGame: () => inOwnGame,
    question,
    move: vi.fn(),
    goBack: vi.fn(),
    start: vi.fn(),
  };
  plugPagePad(elements as unknown as Parameters<typeof plugPagePad>[0], pad.plug, game);
  pad.connect();
  return { pad, game };
}

describe('manette sur la page', () => {
  it('lance la partie avec ≡ depuis la salle seulement', () => {
    const hidden = setUp({ roomHidden: true });
    hidden.pad.press('MENU');
    expect(hidden.game.start).not.toHaveBeenCalled();

    const shown = setUp();
    shown.pad.press('MENU');
    expect(shown.game.start).toHaveBeenCalledOnce();
  });

  it('en partie, pose la question avec ⧉ et ne dirige pas avant le départ', () => {
    const { pad, game } = setUp({ inOwnGame: true });

    pad.press('VIEW');
    pad.hold({ axes: [1, 0, 0, 0] });

    expect(game.question.ask).toHaveBeenCalledOnce();
    expect(game.move).not.toHaveBeenCalled();
  });
});
