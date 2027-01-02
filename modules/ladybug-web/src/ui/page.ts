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
/** La page : relie le serveur, le clavier, la manette, les sons et les éléments affichés. */
import { onLanguageChange, t } from '../i18n/language';
import type { Speaker } from '../audio/sounds';
import {
  describeSession,
  disconnected,
  isLaunched,
  isOver,
  isPlaying,
  myCharacter,
  NEW_SESSION,
  receive,
  request,
  type Session,
} from '../game/session';
import { rumbleMillis } from '../game/rumble';
import { noPad, type PadPlug } from '../input/gamepad';
import { listenKeyboard, type KeyTarget } from '../input/keyboard';
import { connect, type SocketLike } from '../net/connection';
import { immediatePacer, isPaced, type PacerFactory } from '../net/playout';
import type { MoveDirection, ServerMessage } from '../protocol/messages';
import type { Screen } from '../render/stage';
import { type CentredTextElements, showCentredTexts } from './centred-texts';
import { describeDebug } from './debug-panel';
import { type HudElements, showHud } from './hud';
import { createInvite, type InviteElements } from './invite';
import { startMenu, type MenuElements } from './menu';
import { type PadElements, plugPagePad } from './page-pad';
import { createQuitQuestion, type QuitQuestionElements } from './quit-question';
import { createRoom, type RoomElements } from './room';

/** L'adresse de la page : elle donne le lien d'invitation et la session à rejoindre. */
export type Address = Pick<Location, 'origin' | 'search'>;

/** Le nombre de joueurs d'une session neuve ; l'organisateur le change dans la salle. */
const NEW_SESSION_PLAYERS = 2;

export interface PageElements
  extends CentredTextElements, HudElements, InviteElements, PadElements, QuitQuestionElements, RoomElements {
  info: Pick<HTMLElement, 'textContent'>;
  notice: Pick<HTMLElement, 'textContent'>;
  menu: MenuElements;
  /** Dans la partie commune : créer une session ou en rejoindre une. */
  lobbyForm: Pick<HTMLElement, 'hidden'>;
  create: Pick<HTMLButtonElement, 'disabled' | 'addEventListener'>;
  joinForm: Pick<HTMLFormElement, 'addEventListener'>;
  code: Pick<HTMLInputElement, 'value'>;
  join: Pick<HTMLButtonElement, 'disabled'>;
  /** « Connexion perdue », au milieu du niveau. */
  lost: Pick<HTMLElement, 'hidden'>;
  /** Le labyrinthe et son bandeau. */
  board: Pick<HTMLElement, 'hidden'>;
  /** « Lancer la partie » : la salle le règle, la page l'écoute. */
  start: Pick<HTMLButtonElement, 'disabled' | 'hidden' | 'addEventListener'>;
  debug: Pick<HTMLElement, 'textContent' | 'hidden'>;
}

/** Branche la page : les messages du serveur la mettent à jour, ses boutons envoient les demandes. */
export function startPage(
  elements: PageElements,
  socket: SocketLike,
  keys: KeyTarget,
  screen: Screen,
  address: Address,
  speaker: Speaker,
  pace: PacerFactory = immediatePacer,
  plugPad: PadPlug = noPad,
): void {
  let session = NEW_SESSION;
  // le code du lien d'invitation, suivi une seule fois : « Quitter » ne doit pas y ramener
  let invitation = new URLSearchParams(address.search).get('session') ?? '';
  let debug = false;
  // la partie est demandée : un second clic serait refusé par le serveur
  let asked = false;

  const show = (next: Session) => {
    session = next;
    elements.info.textContent = describeSession(session);
    const launched = isLaunched(session);
    elements.notice.textContent = session.notice === '' ? '' : t(session.notice);
    elements.lost.hidden = !session.lost;
    showHud(elements, session);
    const pending = session.requested !== null;
    const multiplayer = menu.render({
      connected: session.connected,
      // là où l'on va, pour ne pas quitter deux fois ni rouvrir la salle qu'on quitte
      place: session.requested ?? session.place,
      pending,
      over: isOver(session),
    });
    elements.lobbyForm.hidden = !multiplayer || session.place !== 'shared' || !session.connected;
    elements.create.disabled = pending;
    elements.join.disabled = pending;
    invite.show(session, multiplayer);
    room.show(session, { multiplayer, asked });
    showCentredTexts(elements, session);
    // pas de labyrinthe en présentation : il arrive avec la première image de la partie
    elements.board.hidden = !launched;
    // la partie finie, la question n'a plus d'objet
    if (elements.board.hidden) {
      question.dismiss();
    }
  };

  const joinSession = (typed: string) => {
    // comme le serveur, sans les espaces et en majuscules
    const code = typed.trim().toUpperCase();
    if (code !== '') {
      send({ type: 'joinSession', code });
      show(request(session, 'session', code));
    }
  };

  /** Un message du serveur, à son heure : images et labyrinthes sortent du tampon de lecture. */
  const handle = (message: ServerMessage, at?: number) => {
    // la salle a répondu (ou refusé) : on peut redemander
    asked = asked && message.type !== 'welcome' && message.type !== 'lobby' && message.type !== 'rejected';
    show(receive(session, message));
    if (message.type === 'welcome' && invitation !== '') {
      const code = invitation;
      invitation = '';
      joinSession(code);
    }
    // après un refus, les listes reprennent ce que dit le serveur
    const newColors = message.type === 'frame' && room.hasNewColors(session);
    if (message.type === 'lobby' || message.type === 'rejected' || newColors) {
      room.list(session);
    }
    if (message.type === 'layout' || message.type === 'frame') {
      screen.draw(message, at);
    }
    if (message.type === 'frame') {
      speaker.play(message.sounds);
      const milliseconds = rumbleMillis(message, myCharacter(session));
      if (milliseconds > 0) {
        rumble(milliseconds);
      }
    }
    // une autre partie commence : les sons de la précédente s'arrêtent
    if (message.type === 'welcome') {
      speaker.stop();
    }
    if (debug && message.type === 'frame') {
      elements.debug.textContent = describeDebug(message, pacer.describe());
    }
  };
  // les images arrivent par à-coups : le tampon les rend une par battement
  const pacer = pace(handle);

  const send = connect(socket, {
    received: (message) => {
      // une autre partie commence : les images de la précédente ne sont plus à montrer
      if (message.type === 'welcome') {
        pacer.clear();
      }
      if (isPaced(message)) {
        pacer.push(message);
      } else {
        handle(message);
      }
    },
    closed: () => {
      pacer.clear();
      speaker.stop();
      show(disconnected(session));
    },
  });

  const room = createRoom(elements, send);
  const invite = createInvite(elements, address.origin, () => show({ ...session, notice: 'COPY_FAILED' }));

  const leave = () => {
    // les images encore en attente sont celles de la partie quittée
    pacer.clear();
    send({ type: 'leave' });
    show(request(session, 'shared'));
  };

  // la partie commune n'est qu'une vitrine derrière le menu
  const inOwnGame = () => !elements.board.hidden && session.place !== 'shared';
  const question = createQuitQuestion(
    elements,
    () => inOwnGame() && session.connected,
    () => {
      leave();
      menu.close();
    },
  );

  const menu = startMenu(elements.menu, () => show(session), {
    playSolo: () => {
      send({ type: 'playSolo', settings: menu.settings() });
      show(request(session, 'solo'));
    },
    leave: () => leave(),
  });

  elements.create.addEventListener('click', () => {
    send({ type: 'createSession', expectedPlayers: NEW_SESSION_PLAYERS, settings: menu.settings() });
    show(request(session, 'session'));
  });
  elements.joinForm.addEventListener('submit', (event) => {
    // sans cela le formulaire recharge la page
    event.preventDefault();
    joinSession(elements.code.value);
  });

  const start = () => {
    send({ type: 'start' });
    asked = true;
    show({ ...session, notice: '' });
  };
  elements.start.addEventListener('click', start);

  const move = (direction: MoveDirection) => send({ type: 'move', direction });
  listenKeyboard(
    keys,
    () => isPlaying(session),
    move,
    () => {
      debug = !debug;
      elements.debug.hidden = !debug;
      screen.setDebug(debug);
    },
    // Échap retire la question, la pose en partie, ou referme la rubrique du menu
    () => {
      if (question.isOpen()) {
        question.dismiss();
      } else if (inOwnGame()) {
        question.ask();
      } else {
        menu.back();
      }
    },
  );

  const rumble = plugPagePad(elements, plugPad, {
    session: () => session,
    inOwnGame,
    question,
    move,
    goBack: () => menu.back(),
    start,
  });

  // une autre langue : la page se réécrit, listes comprises
  onLanguageChange(() => {
    show(session);
    room.list(session);
  });

  show(session);
}
