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

import { fakeTarget } from '../testing/fake-target';
import { connect, gameUrl, type SocketLike } from './connection';

function setUp() {
  const socket = { ...fakeTarget(), send: vi.fn() };
  const listener = { received: vi.fn(), closed: vi.fn() };
  const send = connect(socket as unknown as SocketLike, listener);
  return { socket, listener, send };
}

describe('liaison avec le serveur', () => {
  it('vise le serveur de la page, chiffré ou non comme elle', () => {
    expect(gameUrl({ protocol: 'http:', host: 'localhost:8080' })).toBe('ws://localhost:8080/game');
    expect(gameUrl({ protocol: 'https:', host: 'example.test' })).toBe('wss://example.test/game');
  });

  it('dit bonjour avec la version du protocole dès l’ouverture', () => {
    const { socket } = setUp();

    socket.emit('open');

    expect(socket.send).toHaveBeenCalledWith('{"type":"hello","protocolVersion":10}');
  });

  it('envoie les messages en JSON', () => {
    const { socket, send } = setUp();

    send({ type: 'move', direction: 'UP' });

    expect(socket.send).toHaveBeenCalledWith('{"type":"move","direction":"UP"}');
  });

  it('transmet les messages reçus et la fermeture', () => {
    const { socket, listener } = setUp();

    socket.emit('message', { data: '{"type":"rejected","reason":"SERVER_FULL"}' });
    socket.emit('close');

    expect(listener.received).toHaveBeenCalledWith({ type: 'rejected', reason: 'SERVER_FULL' });
    expect(listener.closed).toHaveBeenCalledOnce();
  });
});
