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
import { rumbleMillis } from '../game/rumble';
import { noPad, type PadPlug } from '../input/gamepad';
import { listenKeyboard, type KeyTarget } from '../input/keyboard';
import { connect, type SocketLike } from '../net/connection';
import { immediatePacer, isPaced, type PacerFactory } from '../net/playout';
import type { GhostLives, LobbyState, MoveDirection, ServerMessage, TeamMember } from '../protocol/messages';
import { colorFolder, type ImageName } from '../render/images';
import type { Screen } from '../render/stage';
import { announcement, openingText } from './announcement';
import { describeDebug } from './debug-panel';
import { startMenu, type MenuElements } from './menu';
import { padControls, type PadPhase } from './pad-controls';
import { createPadNavigation, type PadControl } from './pad-navigation';
import { portraitOf } from './portrait';

/** Ce que la page attend d'une liste déroulante. */
type Choice = Pick<HTMLSelectElement, 'value' | 'disabled' | 'replaceChildren' | 'addEventListener'>;

/** L'adresse de la page : elle donne le lien d'invitation et la session à rejoindre. */
export type Address = Pick<Location, 'origin' | 'search'>;

type CopyButton = Pick<HTMLButtonElement, 'addEventListener'> & { classList: Pick<DOMTokenList, 'add' | 'remove'> };

/** Le temps pendant lequel l'icône de copie reste une coche. */
const COPIED_MS = 1500;

/** Au-delà, les vies s'écrivent : leur nombre, puis un seul rond. */
const SHOWN_LIVES = 5;
/** Le plus grand nombre de Ladybug dans une partie. */
const MAX_LADYBUGS = 4;

export interface PageElements {
  info: Pick<HTMLElement, 'textContent'>;
  notice: Pick<HTMLElement, 'textContent'>;
  menu: MenuElements;
  room: Pick<HTMLElement, 'hidden'>;
  /** Dans la partie commune : créer une session ou en rejoindre une. */
  lobbyForm: Pick<HTMLElement, 'hidden'>;
  /** Le nombre de joueurs de la session à créer. */
  newSize: Pick<HTMLSelectElement, 'value' | 'replaceChildren'>;
  create: Pick<HTMLButtonElement, 'disabled' | 'addEventListener'>;
  joinForm: Pick<HTMLFormElement, 'addEventListener'>;
  code: Pick<HTMLInputElement, 'value'>;
  join: Pick<HTMLButtonElement, 'disabled'>;
  /** Dans une session : le code et le lien à donner aux invités. */
  invite: Pick<HTMLElement, 'hidden'>;
  sessionCode: Pick<HTMLElement, 'textContent'>;
  link: Pick<HTMLElement, 'textContent'>;
  copyCode: CopyButton;
  copyLink: CopyButton;
  /** Met un texte dans le presse-papiers ; faux s'il n'a pas pu. */
  copy(text: string): Promise<boolean>;
  /** La ligne de ce navigateur, affichée une fois le nombre de joueurs choisi. */
  me: Pick<HTMLElement, 'hidden'>;
  /** Le personnage confirmé, écrit à la place de la liste. */
  chosen: Pick<HTMLElement, 'textContent' | 'hidden'>;
  confirmed: Pick<HTMLElement, 'hidden'>;
  change: Pick<HTMLButtonElement, 'hidden' | 'addEventListener'>;
  /** « Connexion perdue », au milieu du niveau. */
  lost: Pick<HTMLElement, 'hidden'>;
  /** Le bandeau de la partie, sous le labyrinthe. */
  hud: Pick<HTMLElement, 'hidden'>;
  hudLevel: Pick<HTMLElement, 'textContent'>;
  hudScore: Pick<HTMLElement, 'textContent'>;
  /** Le nombre de vies, écrit quand il y en a trop pour les montrer une à une. */
  livesCount: Pick<HTMLElement, 'textContent'>;
  lives: Pick<HTMLElement, 'replaceChildren' | 'ariaLabel'>;
  newLife(): Node;
  /** Les étapes du départ (niveau, « Prêt ? », 3, 2, 1), au milieu du niveau. */
  countdown: Pick<HTMLElement, 'textContent' | 'hidden'>;
  /** Le texte d'entre deux écrans, au milieu du niveau lui aussi. */
  announcement: Pick<HTMLElement, 'textContent' | 'hidden'>;
  /** La question posée par Échap ou ⧉ pendant la partie, et ses deux réponses. */
  confirm: Pick<HTMLElement, 'hidden'>;
  confirmYes: Pick<HTMLButtonElement, 'addEventListener' | 'focus'>;
  confirmNo: Pick<HTMLButtonElement, 'addEventListener'>;
  /** Le labyrinthe et son bandeau. */
  board: Pick<HTMLElement, 'hidden'>;
  players: Pick<HTMLElement, 'replaceChildren'>;
  /** L'image de mon personnage. */
  portrait: Pick<HTMLElement, 'replaceChildren'>;
  /** Le nombre de joueurs et son libellé, réservés à l'organisateur. */
  sizeField: Pick<HTMLElement, 'hidden'>;
  size: Choice;
  /** Le nombre de Ladybug, réservé à l'organisateur. */
  ladybugField: Pick<HTMLElement, 'hidden'>;
  ladybugCount: Choice;
  character: Choice & Pick<HTMLSelectElement, 'hidden'>;
  ready: Pick<HTMLButtonElement, 'disabled' | 'hidden' | 'addEventListener'>;
  start: Pick<HTMLButtonElement, 'disabled' | 'hidden' | 'addEventListener'>;
  debug: Pick<HTMLElement, 'textContent' | 'hidden'>;
  /** Les boutons et les listes que la manette peut atteindre à cet instant. */
  reachable(): PadControl[];
  /** Les commandes de la manette, montrées tant que ⧉ est tenu. */
  padHelp: Pick<HTMLElement, 'hidden'>;
  mute: Pick<HTMLButtonElement, 'click'>;
  newOption(value: string, label: string): HTMLOptionElement;
  newPortrait(layers: ImageName[]): Node;
  newLine(...parts: (Node | string)[]): Node;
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
  // les images ne sont refaites que si un fantôme de plus est connu
  let drawnColors = '';

  // les listes ne sont pas refaites à chaque image : 25 fois par seconde, le choix serait perdu
  const listRoom = (room: LobbyState) => {
    const sizes = Array.from({ length: room.maxPlayers }, (_, index) => String(index + 1));
    elements.size.replaceChildren(
      elements.newOption('0', t('choose')),
      ...sizes.map((size) => elements.newOption(size, size)),
    );
    elements.size.value = String(room.expectedPlayers);
    elements.ladybugCount.replaceChildren(
      ...Array.from({ length: MAX_LADYBUGS }, (_, index) => elements.newOption(String(index + 1), String(index + 1))),
    );
    elements.ladybugCount.value = String(room.ladybugs.length);
    elements.character.replaceChildren(
      ...room.characters.map((name) => elements.newOption(name, name)),
      elements.newOption('', t('watch')),
    );
    elements.character.value = myCharacter(session);
    const portrait = (character: string) => elements.newPortrait(portraitOf(character, session.ghostColors, room.ladybugs));
    elements.portrait.replaceChildren(portrait(myCharacter(session)));
    elements.players.replaceChildren(
      ...listOthers(session).map(({ character, text }) =>
        character === null ? elements.newLine(text) : elements.newLine(portrait(character), text),
      ),
    );
    drawnColors = Object.keys(session.ghostColors).join();
  };

  // l'image de chaque fantôme, suivie de son nombre de vies
  const ghostEntries = (ghostLives: GhostLives[]) =>
    ghostLives.flatMap((life) => [
      elements.newPortrait(portraitOf(life.name, { [life.name]: life.color })),
      String(life.leftLifes),
    ]);

  // seuls les Ladybug dont les vies comptent : un seul, un rond par vie ; à plusieurs, chacun
  // son image et son nombre ; puis les fantômes des joueurs
  const showLives = (members: TeamMember[], ghostLives: GhostLives[]) => {
    const team = members.filter((member) => member.countsLives);
    const ghostLabels = ghostLives.map((life) => `${life.name} : ${t('lifeCount', life.leftLifes)}`);
    if (team.length > 1) {
      elements.livesCount.textContent = '';
      elements.lives.ariaLabel = [
        ...team.map((member) => `${member.name} : ${t('lifeCount', member.leftLifes)}`),
        ...ghostLabels,
      ].join(', ');
      elements.lives.replaceChildren(
        ...team.flatMap((member) => [
          elements.newPortrait([`${colorFolder(member.color)}/ladybug-right`]),
          String(member.leftLifes),
        ]),
        ...ghostEntries(ghostLives),
      );
      return;
    }
    const lifes = team[0]?.leftLifes ?? 0;
    const many = lifes > SHOWN_LIVES;
    elements.livesCount.textContent = many ? String(lifes) : '';
    elements.lives.ariaLabel = [t('lifeCount', lifes), ...ghostLabels].join(', ');
    elements.lives.replaceChildren(
      ...Array.from({ length: many ? 1 : lifes }, () => elements.newLife()),
      ...ghostEntries(ghostLives),
    );
  };

  // au départ, les étapes ; ensuite, le texte d'entre deux écrans. La perte de la liaison passe avant
  const showCentredTexts = () => {
    const step = openingText(session.opening, session.numLevel);
    elements.countdown.hidden = step === '' || session.lost;
    elements.countdown.textContent = step;
    const lines = announcement(session.status, session.numLevel, session.score);
    elements.announcement.hidden = lines.length === 0 || step !== '' || session.lost;
    elements.announcement.textContent = lines.join('\n');
  };

  const show = (next: Session) => {
    session = next;
    const waiting = isWaiting(session);
    const organizer = isOrganizer(session);
    elements.info.textContent = describeSession(session);
    // de la première image après la présentation jusqu'au retour à celle-ci
    const launched = session.status !== null && session.status !== 'PROGRAM_PRESENTATION';
    elements.notice.textContent = session.notice === '' ? '' : t(session.notice);
    elements.lost.hidden = !session.lost;
    elements.hud.hidden = !launched;
    elements.hudLevel.textContent = String(session.numLevel);
    elements.hudScore.textContent = String(session.score);
    showLives(session.team, session.ghostLives);
    const pending = session.requested !== null;
    const multiplayer = menu.render({
      connected: session.connected,
      place: session.place,
      pending,
      over: isOver(session),
      // seul l'organisateur règle sa session, et plus personne une fois la partie lancée
      locked: launched || (session.lobby?.countdown ?? 0) > 0 || (session.place === 'session' && !organizer),
    });
    const inSession = session.place === 'session';
    elements.lobbyForm.hidden = !multiplayer || session.place !== 'shared' || !session.connected;
    elements.create.disabled = pending;
    elements.join.disabled = pending;
    // le code ne sert qu'à inviter : seul l'organisateur le voit, avant de lancer la partie
    elements.invite.hidden = !multiplayer || !inSession || !organizer || launched || session.code === '';
    elements.sessionCode.textContent = session.code;
    elements.link.textContent = `${address.origin}/?session=${session.code}`;
    elements.room.hidden = !multiplayer || !inSession || !waiting;
    elements.sizeField.hidden = !organizer;
    elements.start.hidden = !organizer;
    elements.size.disabled = !waiting || !organizer;
    elements.ladybugField.hidden = !organizer;
    elements.ladybugCount.disabled = !waiting || !organizer;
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
    showCentredTexts();
    // pas de labyrinthe en présentation : il arrive avec la première image de la partie
    elements.board.hidden = !launched;
    // la partie finie, la question n'a plus d'objet
    if (elements.board.hidden) {
      elements.confirm.hidden = true;
    }
    elements.start.disabled = asked || counting || !waiting || !organizer || !session.lobby?.canStart;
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
    const newColors = message.type === 'frame' && Object.keys(session.ghostColors).join() !== drawnColors;
    if ((message.type === 'lobby' || message.type === 'rejected' || newColors) && session.lobby !== null) {
      listRoom(session.lobby);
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

  const leave = () => {
    // les images encore en attente sont celles de la partie quittée
    pacer.clear();
    send({ type: 'leave' });
    show(request(session, 'shared'));
  };

  // la partie commune n'est qu'une vitrine derrière le menu
  const inOwnGame = () => !elements.board.hidden && session.place !== 'shared';
  const askToQuit = () => {
    if (inOwnGame() && session.connected) {
      elements.confirm.hidden = false;
      elements.confirmYes.focus();
    }
  };
  const keepPlaying = () => {
    elements.confirm.hidden = true;
  };
  const confirmQuit = () => {
    elements.confirm.hidden = true;
    leave();
  };
  elements.confirmYes.addEventListener('click', confirmQuit);
  elements.confirmNo.addEventListener('click', keepPlaying);

  const menu = startMenu(elements.menu, () => show(session), {
    playSolo: () => {
      send({ type: 'playSolo', settings: menu.settings() });
      show(request(session, 'solo'));
    },
    leave: () => leave(),
    // l'organisateur peut changer les réglages de sa session jusqu'au lancement
    settingsChanged: () => {
      if (session.place === 'session' && isWaiting(session) && isOrganizer(session)) {
        send({ type: 'settings', settings: menu.settings() });
      }
    },
  });

  const copies = (button: CopyButton, shown: Pick<HTMLElement, 'textContent'>) => {
    button.addEventListener('click', async () => {
      if (await elements.copy(shown.textContent ?? '')) {
        button.classList.add('done');
        setTimeout(() => button.classList.remove('done'), COPIED_MS);
      } else {
        show({ ...session, notice: 'COPY_FAILED' });
      }
    });
  };
  copies(elements.copyCode, elements.sessionCode);
  copies(elements.copyLink, elements.link);

  elements.newSize.replaceChildren(...['1', '2', '3', '4'].map((size) => elements.newOption(size, size)));
  elements.newSize.value = '2';
  elements.create.addEventListener('click', () => {
    send({ type: 'createSession', expectedPlayers: Number(elements.newSize.value), settings: menu.settings() });
    show(request(session, 'session'));
  });
  elements.joinForm.addEventListener('submit', (event) => {
    // sans cela le formulaire recharge la page
    event.preventDefault();
    joinSession(elements.code.value);
  });

  elements.size.addEventListener('change', () => {
    send({ type: 'expectPlayers', count: Number(elements.size.value) });
  });
  elements.ladybugCount.addEventListener('change', () => {
    send({ type: 'ladybugCount', count: Number(elements.ladybugCount.value) });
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
    // Échap pose la question, ou la retire
    () => (elements.confirm.hidden ? askToQuit() : keepPlaying()),
  );

  const isTaken = (character: string) =>
    session.lobby?.players.some((player) => player.character === character && player.name !== session.playerName) ?? false;
  const navigation = createPadNavigation(
    () => elements.reachable(),
    (control, value) => control !== (elements.character as unknown) || !isTaken(value),
  );
  const goBack = () => {
    if (menu.isPanelOpen()) {
      menu.closePanel();
    } else if (!elements.menu.quit.hidden && !elements.menu.quit.disabled) {
      leave();
    }
  };
  const padPhase = (): PadPhase => {
    if (!elements.confirm.hidden) {
      return 'question';
    }
    return inOwnGame() ? 'game' : 'menu';
  };
  const rumble = plugPad(
    padControls({
      phase: padPhase,
      move: (direction) => {
        if (isPlaying(session)) {
          move(direction);
        }
      },
      askToQuit,
      confirmQuit,
      keepPlaying,
      navigate: (direction) => navigation.go(direction),
      activate: () => navigation.activate(),
      goBack,
      start: () => {
        if (!elements.room.hidden && !elements.start.disabled) {
          start();
        }
      },
      toggleSound: () => elements.mute.click(),
      showHelp: (shown) => {
        elements.padHelp.hidden = !shown;
      },
    }),
  );

  // une autre langue : la page se réécrit, listes comprises
  onLanguageChange(() => {
    show(session);
    if (session.lobby !== null) {
      listRoom(session.lobby);
    }
  });

  show(session);
}
