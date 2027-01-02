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
/** La salle d'une session : le nombre de joueurs, les personnages et « Prêt ». */
import { isOrganizer, isReady, isWaiting, listOthers, myCharacter, type Session } from '../game/session';
import { t } from '../i18n/language';
import type { Send } from '../net/connection';
import type { ImageName } from '../render/images';
import { portraitOf } from './portrait';

/** Le plus grand nombre de Ladybug dans une partie. */
const MAX_LADYBUGS = 4;

/** Ce que la salle attend d'une liste déroulante. */
type Choice = Pick<HTMLSelectElement, 'value' | 'disabled' | 'replaceChildren' | 'addEventListener'>;

export interface RoomElements {
  room: Pick<HTMLElement, 'hidden'>;
  /** La ligne de ce navigateur, affichée une fois le nombre de joueurs choisi. */
  me: Pick<HTMLElement, 'hidden'>;
  /** Le personnage confirmé, écrit à la place de la liste. */
  chosen: Pick<HTMLElement, 'textContent' | 'hidden'>;
  confirmed: Pick<HTMLElement, 'hidden'>;
  change: Pick<HTMLButtonElement, 'hidden' | 'addEventListener'>;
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
  newOption(value: string, label: string): HTMLOptionElement;
  newPortrait(layers: ImageName[]): Node;
  newLine(...parts: (Node | string)[]): Node;
}

/** Ce que la salle ne lit pas dans la session. */
export interface RoomContext {
  /** La rubrique « Multijoueur » est ouverte. */
  multiplayer: boolean;
  /** La partie est demandée, sans réponse pour l'instant. */
  asked: boolean;
}

export interface Room {
  /** Montre ou cache la salle et ses commandes. */
  show(session: Session, context: RoomContext): void;
  /** Refait les listes, d'après la salle que décrit le serveur. */
  list(session: Session): void;
  /** Vrai quand un fantôme de plus est connu : les images sont alors à refaire. */
  hasNewColors(session: Session): boolean;
}

export function createRoom(elements: RoomElements, send: Send): Room {
  // les images ne sont refaites que si un fantôme de plus est connu
  let drawnColors = '';
  const colorsOf = (session: Session) => Object.keys(session.ghostColors).join();

  /** Les choix d'un nombre, de 1 à ce maximum. */
  const countOptions = (max: number) =>
    Array.from({ length: max }, (_, index) => elements.newOption(String(index + 1), String(index + 1)));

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

  return {
    show(session, { multiplayer, asked }) {
      const waiting = isWaiting(session);
      const organizer = isOrganizer(session);
      const ready = isReady(session);
      const counting = (session.lobby?.countdown ?? 0) > 0;
      elements.room.hidden = !multiplayer || session.place !== 'session' || !waiting;
      elements.sizeField.hidden = !organizer;
      elements.start.hidden = !organizer;
      elements.size.disabled = !waiting || !organizer;
      elements.ladybugField.hidden = !organizer;
      elements.ladybugCount.disabled = !waiting || !organizer;
      elements.me.hidden = (session.lobby?.expectedPlayers ?? 0) === 0;
      elements.character.disabled = !waiting;
      elements.character.hidden = ready;
      elements.chosen.hidden = !ready;
      elements.chosen.textContent = myCharacter(session);
      elements.ready.disabled = !waiting || !myCharacter(session);
      elements.ready.hidden = ready;
      elements.confirmed.hidden = !ready;
      elements.change.hidden = !ready;
      elements.start.disabled = asked || counting || !waiting || !organizer || !session.lobby?.canStart;
    },

    // les listes ne sont pas refaites à chaque image : 25 fois par seconde, le choix serait perdu
    list(session) {
      const lobby = session.lobby;
      if (lobby === null) {
        return;
      }
      elements.size.replaceChildren(elements.newOption('0', t('choose')), ...countOptions(lobby.maxPlayers));
      elements.size.value = String(lobby.expectedPlayers);
      elements.ladybugCount.replaceChildren(...countOptions(MAX_LADYBUGS));
      elements.ladybugCount.value = String(lobby.ladybugs.length);
      elements.character.replaceChildren(
        ...lobby.characters.map((name) => elements.newOption(name, name)),
        elements.newOption('', t('watch')),
      );
      elements.character.value = myCharacter(session);
      const portrait = (character: string) => elements.newPortrait(portraitOf(character, session.ghostColors, lobby.ladybugs));
      elements.portrait.replaceChildren(portrait(myCharacter(session)));
      elements.players.replaceChildren(
        ...listOthers(session).map(({ character, text }) =>
          character === null ? elements.newLine(text) : elements.newLine(portrait(character), text),
        ),
      );
      drawnColors = colorsOf(session);
    },

    hasNewColors: (session) => colorsOf(session) !== drawnColors,
  };
}
