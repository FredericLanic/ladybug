/** La page : relie le serveur, le clavier et les éléments affichés. */
import {
  describePlayers,
  describeSession,
  disconnected,
  isOrganizer,
  isPlaying,
  isReady,
  isWaiting,
  myCharacter,
  NEW_SESSION,
  receive,
  type Session,
} from '../game/session';
import { listenKeyboard, type KeyTarget } from '../input/keyboard';
import { connect, type SocketLike } from '../net/connection';
import type { LobbyState } from '../protocol/messages';
import type { Screen } from '../render/stage';
import { describeDebug } from './debug-panel';

type Choice = Pick<HTMLSelectElement, 'value' | 'disabled' | 'replaceChildren' | 'addEventListener'>;

export interface PageElements {
  info: Pick<HTMLElement, 'textContent'>;
  notice: Pick<HTMLElement, 'textContent'>;
  room: Pick<HTMLElement, 'hidden'>;
  players: Pick<HTMLElement, 'textContent'>;
  /** Le nombre de joueurs et son libellé, réservés à l'organisateur. */
  sizeField: Pick<HTMLElement, 'hidden'>;
  size: Choice;
  character: Choice;
  ready: Pick<HTMLButtonElement, 'disabled' | 'textContent' | 'addEventListener'>;
  start: Pick<HTMLButtonElement, 'disabled' | 'hidden' | 'addEventListener'>;
  debug: Pick<HTMLElement, 'textContent' | 'hidden'>;
  newOption(value: string, label: string): HTMLOptionElement;
}

export function startPage(elements: PageElements, socket: SocketLike, keys: KeyTarget, screen: Screen): void {
  let session = NEW_SESSION;
  let debug = false;
  // la partie est demandée : un second clic serait refusé par le serveur
  let asked = false;

  // les listes ne sont refaites qu'avec la salle : 25 fois par seconde, le choix serait perdu
  const listRoom = (room: LobbyState) => {
    const sizes = Array.from({ length: room.maxPlayers }, (_, index) => String(index + 1));
    elements.size.replaceChildren(
      elements.newOption('0', 'Choisir…'),
      ...sizes.map((size) => elements.newOption(size, size)),
    );
    elements.size.value = String(room.expectedPlayers);
    elements.character.replaceChildren(
      ...room.characters.map((name) => elements.newOption(name, name)),
      elements.newOption('', 'Regarder'),
    );
    elements.character.value = myCharacter(session);
    elements.players.textContent = describePlayers(session);
  };

  const show = (next: Session) => {
    session = next;
    const waiting = isWaiting(session);
    const organizer = isOrganizer(session);
    elements.info.textContent = describeSession(session);
    elements.notice.textContent = session.notice;
    elements.room.hidden = !waiting;
    elements.sizeField.hidden = !organizer;
    elements.start.hidden = !organizer;
    elements.size.disabled = !waiting || !organizer;
    elements.character.disabled = !waiting;
    elements.ready.disabled = !waiting || !myCharacter(session);
    elements.ready.textContent = isReady(session) ? 'Pas prêt' : 'Prêt';
    const counting = (session.lobby?.countdown ?? 0) > 0;
    elements.start.disabled = asked || counting || !waiting || !organizer || !session.lobby?.canStart;
  };

  const send = connect(socket, {
    received: (message) => {
      // la salle a répondu (ou refusé) : on peut redemander
      asked = asked && message.type !== 'lobby' && message.type !== 'rejected';
      show(receive(session, message));
      // après un refus, les listes reprennent ce que dit le serveur
      if ((message.type === 'lobby' || message.type === 'rejected') && session.lobby !== null) {
        listRoom(session.lobby);
      }
      if (message.type === 'layout' || message.type === 'frame') {
        screen.draw(message);
      }
      if (debug && message.type === 'frame') {
        elements.debug.textContent = describeDebug(message);
      }
    },
    closed: () => show(disconnected(session)),
  });

  elements.size.addEventListener('change', () => {
    send({ type: 'expectPlayers', count: Number(elements.size.value) });
  });
  elements.character.addEventListener('change', () => {
    send({ type: 'chooseCharacter', character: elements.character.value || null });
  });
  elements.ready.addEventListener('click', () => {
    send({ type: 'ready', ready: !isReady(session) });
  });
  elements.start.addEventListener('click', () => {
    send({ type: 'start' });
    asked = true;
    show({ ...session, notice: '' });
  });

  listenKeyboard(
    keys,
    () => isPlaying(session),
    (direction) => send({ type: 'move', direction }),
    () => {
      debug = !debug;
      elements.debug.hidden = !debug;
      screen.setDebug(debug);
    },
  );

  show(session);
}
