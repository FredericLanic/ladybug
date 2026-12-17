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
/** La liaison WebSocket avec le serveur : le « bonjour », puis des messages en JSON. */
import { PROTOCOL_VERSION, type ClientMessage, type ServerMessage } from '../protocol/messages';
import { createFrameAssembler } from './frame-assembler';

/** Ce qu'on utilise d'un WebSocket (les tests en fournissent un faux). */
export type SocketLike = Pick<WebSocket, 'send' | 'addEventListener'>;

export interface ConnectionListener {
  received(message: ServerMessage): void;
  closed(): void;
}

export type Send = (message: ClientMessage) => void;

/** L'adresse du jeu, sur le serveur qui a servi la page. */
export function gameUrl(location: Pick<Location, 'protocol' | 'host'>): string {
  const protocol = location.protocol === 'https:' ? 'wss' : 'ws';
  return `${protocol}://${location.host}/game`;
}

export function connect(socket: SocketLike, listener: ConnectionListener): Send {
  const send: Send = (message) => socket.send(JSON.stringify(message));
  socket.addEventListener('open', () => send({ type: 'hello', protocolVersion: PROTOCOL_VERSION }));
  const assemble = createFrameAssembler();
  socket.addEventListener('message', (event) => {
    const message = assemble(JSON.parse(event.data) as ServerMessage);
    if (message !== null) {
      listener.received(message);
    }
  });
  socket.addEventListener('close', () => listener.closed());
  return send;
}
