/** La liaison WebSocket avec le serveur : le « bonjour », puis des messages en JSON. */
import { PROTOCOL_VERSION, type ClientMessage, type ServerMessage } from '../protocol/messages';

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
  socket.addEventListener('message', (event) => listener.received(JSON.parse(event.data) as ServerMessage));
  socket.addEventListener('close', () => listener.closed());
  return send;
}
