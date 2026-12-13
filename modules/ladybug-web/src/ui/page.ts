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
/** La page : relie le serveur, le clavier et les éléments affichés. */
import {
  describeSession,
  disconnected,
  isOrganizer,
  isOver,
  isPlaying,
  isReady,
  isWaiting,
  listOthers,
  myCharacter,
  NEW_SESSION,
  receive,
  request,
  type Session,
} from '../game/session';
import { listenKeyboard, type KeyTarget } from '../input/keyboard';
import { connect, type SocketLike } from '../net/connection';
import type { LobbyState } from '../protocol/messages';
import type { ImageName } from '../render/images';
import type { Screen } from '../render/stage';
import { describeDebug } from './debug-panel';
import { startMenu, type MenuElements } from './menu';
import { portraitOf } from './portrait';

/** Ce que la page attend d'une liste déroulante. */
type Choice = Pick<HTMLSelectElement, 'value' | 'disabled' | 'replaceChildren' | 'addEventListener'>;

export interface PageElements {
  info: Pick<HTMLElement, 'textContent'>;
  notice: Pick<HTMLElement, 'textContent'>;
  menu: MenuElements;
  room: Pick<HTMLElement, 'hidden'>;
  /** La ligne de ce navigateur, affichée une fois le nombre de joueurs choisi. */
  me: Pick<HTMLElement, 'hidden'>;
  /** Le personnage confirmé, écrit à la place de la liste. */
  chosen: Pick<HTMLElement, 'textContent' | 'hidden'>;
  confirmed: Pick<HTMLElement, 'hidden'>;
  change: Pick<HTMLButtonElement, 'hidden' | 'addEventListener'>;
  /** Le décompte, au milieu du niveau. */
  countdown: Pick<HTMLElement, 'textContent' | 'hidden'>;
  players: Pick<HTMLElement, 'replaceChildren'>;
  /** L'image de mon personnage. */
  portrait: Pick<HTMLElement, 'replaceChildren'>;
  /** Le nombre de joueurs et son libellé, réservés à l'organisateur. */
  sizeField: Pick<HTMLElement, 'hidden'>;
  size: Choice;
  character: Choice & Pick<HTMLSelectElement, 'hidden'>;
  ready: Pick<HTMLButtonElement, 'disabled' | 'hidden' | 'addEventListener'>;
  start: Pick<HTMLButtonElement, 'disabled' | 'hidden' | 'addEventListener'>;
  debug: Pick<HTMLElement, 'textContent' | 'hidden'>;
  newOption(value: string, label: string): HTMLOptionElement;
  newPortrait(layers: ImageName[]): Node;
  newLine(...parts: (Node | string)[]): Node;
}

/** Branche la page : les messages du serveur la mettent à jour, ses boutons envoient les demandes. */
export function startPage(elements: PageElements, socket: SocketLike, keys: KeyTarget, screen: Screen): void {
  let session = NEW_SESSION;
  let debug = false;
  // la partie est demandée : un second clic serait refusé par le serveur
  let asked = false;
  // les images ne sont refaites que si un fantôme de plus est connu
  let drawnColors = '';

  // les listes ne sont pas refaites à chaque image : 25 fois par seconde, le choix serait perdu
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
    const portrait = (character: string) => elements.newPortrait(portraitOf(character, session.ghostColors));
    elements.portrait.replaceChildren(portrait(myCharacter(session)));
    elements.players.replaceChildren(
      ...listOthers(session).map(({ character, text }) =>
        character === null ? elements.newLine(text) : elements.newLine(portrait(character), text),
      ),
    );
    drawnColors = Object.keys(session.ghostColors).join();
  };

  const show = (next: Session) => {
    session = next;
    const waiting = isWaiting(session);
    const organizer = isOrganizer(session);
    elements.info.textContent = describeSession(session);
    elements.notice.textContent = session.notice;
    elements.room.hidden = !menu.render({
      connected: session.connected,
      waiting,
      solo: session.solo,
      pending: session.requested !== null,
      over: isOver(session),
    });
    elements.sizeField.hidden = !organizer;
    elements.start.hidden = !organizer;
    elements.size.disabled = !waiting || !organizer;
    const ready = isReady(session);
    elements.me.hidden = (session.lobby?.expectedPlayers ?? 0) === 0;
    elements.character.disabled = !waiting;
    elements.character.hidden = ready;
    elements.chosen.hidden = !ready;
    elements.chosen.textContent = myCharacter(session);
    elements.ready.disabled = !waiting || !myCharacter(session);
    elements.ready.hidden = ready;
    elements.confirmed.hidden = !ready;
    elements.change.hidden = !ready;
    const count = session.lobby?.countdown ?? 0;
    const counting = count > 0;
    elements.countdown.hidden = !waiting || !counting;
    elements.countdown.textContent = String(count);
    elements.start.disabled = asked || counting || !waiting || !organizer || !session.lobby?.canStart;
  };

  const send = connect(socket, {
    received: (message) => {
      // la salle a répondu (ou refusé) : on peut redemander
      asked = asked && message.type !== 'welcome' && message.type !== 'lobby' && message.type !== 'rejected';
      show(receive(session, message));
      // après un refus, les listes reprennent ce que dit le serveur
      const newColors = message.type === 'frame' && Object.keys(session.ghostColors).join() !== drawnColors;
      if ((message.type === 'lobby' || message.type === 'rejected' || newColors) && session.lobby !== null) {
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

  const menu = startMenu(elements.menu, () => show(session), {
    playSolo: () => {
      send({ type: 'playSolo', settings: menu.settings() });
      show(request(session, 'solo'));
    },
    leave: () => {
      send({ type: 'leave' });
      show(request(session, 'shared'));
    },
  });

  elements.size.addEventListener('change', () => {
    send({ type: 'expectPlayers', count: Number(elements.size.value) });
  });
  elements.character.addEventListener('change', () => {
    send({ type: 'chooseCharacter', character: elements.character.value || null });
  });
  elements.ready.addEventListener('click', () => {
    send({ type: 'ready', ready: true });
  });
  elements.change.addEventListener('click', () => {
    send({ type: 'ready', ready: false });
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
