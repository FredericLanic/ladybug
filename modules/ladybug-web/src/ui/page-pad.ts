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
/** La manette sur la page : ce que chaque bouton y fait, selon qu'on est au menu ou en partie. */
import { isPlaying, type Session } from '../game/session';
import type { PadPlug, Rumble } from '../input/gamepad';
import type { MoveDirection } from '../protocol/messages';
import { padControls, type PadPhase } from './pad-controls';
import { createPadNavigation, type PadControl } from './pad-navigation';
import type { QuitQuestion } from './quit-question';
import type { RoomElements } from './room';

export interface PadElements {
  /** Les boutons et les listes que la manette peut atteindre à cet instant. */
  reachable(): PadControl[];
  /** Les commandes de la manette, montrées tant que ⧉ est tenu. */
  padHelp: Pick<HTMLElement, 'hidden'>;
  mute: Pick<HTMLButtonElement, 'click'>;
}

/** Ce que la manette demande à la page. */
export interface PadGame {
  session(): Session;
  inOwnGame(): boolean;
  question: QuitQuestion;
  move(direction: MoveDirection): void;
  /** Referme la rubrique ouverte, sinon quitte la salle. */
  goBack(): void;
  start(): void;
}

/** @returns de quoi faire vibrer la manette */
export function plugPagePad(
  elements: PadElements & Pick<RoomElements, 'room' | 'start' | 'character'>,
  plugPad: PadPlug,
  game: PadGame,
): Rumble {
  const isTaken = (character: string) => {
    const { lobby, playerName } = game.session();
    return lobby?.players.some((player) => player.character === character && player.name !== playerName) ?? false;
  };
  const navigation = createPadNavigation(
    () => elements.reachable(),
    (control, value) => control !== (elements.character as unknown) || !isTaken(value),
  );
  const phase = (): PadPhase => {
    if (game.question.isOpen()) {
      return 'question';
    }
    return game.inOwnGame() ? 'game' : 'menu';
  };
  return plugPad(
    padControls({
      phase,
      move: (direction) => {
        if (isPlaying(game.session())) {
          game.move(direction);
        }
      },
      askToQuit: () => game.question.ask(),
      confirmQuit: () => game.question.confirm(),
      keepPlaying: () => game.question.dismiss(),
      navigate: (direction) => navigation.go(direction),
      activate: () => navigation.activate(),
      goBack: () => game.goBack(),
      start: () => {
        if (!elements.room.hidden && !elements.start.disabled) {
          game.start();
        }
      },
      toggleSound: () => elements.mute.click(),
      showHelp: (shown) => {
        elements.padHelp.hidden = !shown;
      },
    }),
  );
}
