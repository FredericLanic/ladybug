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
/** Ce que fait la manette selon ce que montre la page. */
import type { PadButton, PadListener } from '../input/gamepad';
import type { MoveDirection } from '../protocol/messages';

/** La question « Quitter ? », la partie, ou le menu avec la salle. */
export type PadPhase = 'question' | 'game' | 'menu';

/** Les actions de la page, les mêmes que celles du clavier et des boutons. */
export interface PadActions {
  phase(): PadPhase;
  move(direction: MoveDirection): void;
  askToQuit(): void;
  /** Répond « Oui » à la question. */
  confirmQuit(): void;
  /** Répond « Non » à la question. */
  keepPlaying(): void;
}

/** Comme sur les jeux Xbox et au bureau : A = oui, B = non, ⧉ = quitter. */
export function padControls(actions: PadActions): PadListener {
  const inQuestion: Partial<Record<PadButton, () => void>> = {
    A: () => actions.confirmQuit(),
    B: () => actions.keepPlaying(),
  };
  const inGame: Partial<Record<PadButton, () => void>> = {
    VIEW: () => actions.askToQuit(),
  };
  const buttons: Record<PadPhase, Partial<Record<PadButton, () => void>>> = {
    question: inQuestion,
    game: inGame,
    menu: {},
  };

  return {
    pressed: (button) => buttons[actions.phase()][button]?.(),
    released: () => {},
    pushed: () => {},
    steered: (direction) => {
      if (actions.phase() === 'game') {
        actions.move(direction);
      }
    },
  };
}
