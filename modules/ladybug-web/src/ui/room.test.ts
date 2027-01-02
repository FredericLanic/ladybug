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
import { fakeTarget } from '../testing/fake-target';
import { sampleLobby } from '../testing/sample-lobby';
import { createRoom, type RoomElements } from './room';

function setUp() {
  const choice = () => ({ ...fakeTarget(), value: '', disabled: false, hidden: false, replaceChildren: vi.fn() });
  const button = () => ({ ...fakeTarget(), disabled: false, hidden: false });
  const panel = () => ({ hidden: false, textContent: '', replaceChildren: vi.fn() });
  const elements = {
    room: panel(),
    me: panel(),
    chosen: panel(),
    confirmed: panel(),
    players: panel(),
    portrait: panel(),
    sizeField: panel(),
    ladybugField: panel(),
    change: button(),
    ready: button(),
    start: button(),
    size: choice(),
    ladybugCount: choice(),
    character: choice(),
    newOption: (value: string) => value,
    newPortrait: () => 'image',
    newLine: (...parts: string[]) => parts.join(' '),
  };
  const send = vi.fn();
  const room = createRoom(elements as unknown as RoomElements, send);
  return { elements, send, room };
}

/** Dans une session, comme organisateur « joueur-1 », qui tient Ladybug. */
const inSession: Session = {
  ...NEW_SESSION,
  connected: true,
  place: 'session',
  status: 'PROGRAM_PRESENTATION',
  playerName: 'joueur-1',
  lobby: sampleLobby(),
};

describe('salle', () => {
  it('ne se montre que sous « Multijoueur »', () => {
    const { elements, room } = setUp();

    room.show(inSession, { multiplayer: false, asked: false });
    expect(elements.room.hidden).toBe(true);
    room.show(inSession, { multiplayer: true, asked: false });
    expect(elements.room.hidden).toBe(false);
    expect(elements.start.disabled).toBe(false);
  });

  it('bloque le départ déjà demandé', () => {
    const { elements, room } = setUp();

    room.show(inSession, { multiplayer: true, asked: true });

    expect(elements.start.disabled).toBe(true);
  });

  it('ne fait pas de listes avant d’avoir reçu la salle', () => {
    const { elements, room } = setUp();

    room.list(NEW_SESSION);

    expect(elements.size.replaceChildren).not.toHaveBeenCalled();
  });

  it('signale un fantôme de plus tant que son image n’est pas faite', () => {
    const { room } = setUp();
    const colored: Session = { ...inSession, ghostColors: { Krok: 'RED' } };

    expect(room.hasNewColors(colored)).toBe(true);
    room.list(colored);
    expect(room.hasNewColors(colored)).toBe(false);
  });

  it('envoie les choix du joueur', () => {
    const { elements, send } = setUp();
    elements.size.value = '3';

    elements.size.emit('change');
    elements.change.emit('click');

    expect(send.mock.calls).toStrictEqual([[{ type: 'expectPlayers', count: 3 }], [{ type: 'ready', ready: false }]]);
  });
});
