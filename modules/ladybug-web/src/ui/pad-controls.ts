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
  /** Déplace la sélection dans le menu et la salle, ou change la valeur d'une liste. */
  navigate(direction: MoveDirection): void;
  activate(): void;
  /** Referme la rubrique ouverte, sinon quitte la salle. */
  goBack(): void;
  start(): void;
  toggleSound(): void;
  showHelp(shown: boolean): void;
}

/** Comme sur les jeux Xbox et au bureau : A = oui, B = non, ⧉ = quitter ou aide, ≡ = lancer. */
export function padControls(actions: PadActions): PadListener {
  const inQuestion: Partial<Record<PadButton, () => void>> = {
    A: () => actions.confirmQuit(),
    B: () => actions.keepPlaying(),
  };
  const inGame: Partial<Record<PadButton, () => void>> = {
    VIEW: () => actions.askToQuit(),
    UP: () => actions.toggleSound(),
  };
  const inMenu: Partial<Record<PadButton, () => void>> = {
    A: () => actions.activate(),
    B: () => actions.goBack(),
    MENU: () => actions.start(),
    VIEW: () => actions.showHelp(true),
    UP: () => actions.navigate('UP'),
    DOWN: () => actions.navigate('DOWN'),
    LEFT: () => actions.navigate('LEFT'),
    RIGHT: () => actions.navigate('RIGHT'),
  };
  const buttons: Record<PadPhase, Partial<Record<PadButton, () => void>>> = {
    question: inQuestion,
    game: inGame,
    menu: inMenu,
  };

  return {
    pressed: (button) => buttons[actions.phase()][button]?.(),
    // l'aide se montre tant que ⧉ est tenu, comme au bureau
    released: (button) => {
      if (button === 'VIEW') {
        actions.showHelp(false);
      }
    },
    pushed: (direction) => {
      if (actions.phase() === 'menu') {
        actions.navigate(direction);
      }
    },
    steered: (direction) => {
      if (actions.phase() === 'game') {
        actions.move(direction);
      }
    },
  };
}
