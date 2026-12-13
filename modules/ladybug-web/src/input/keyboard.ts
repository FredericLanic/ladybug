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
/** Les flèches du clavier, envoyées au serveur pendant la partie ; Entrée pour le mode debug. */
import type { MoveDirection } from '../protocol/messages';

const DIRECTIONS: Record<string, MoveDirection> = {
  ArrowUp: 'UP',
  ArrowDown: 'DOWN',
  ArrowLeft: 'LEFT',
  ArrowRight: 'RIGHT',
};

export type KeyTarget = Pick<Window, 'addEventListener'>;

export function listenKeyboard(
  target: KeyTarget,
  isPlaying: () => boolean,
  move: (direction: MoveDirection) => void,
  toggleDebug: () => void,
) {
  target.addEventListener('keydown', (event) => {
    // comme au bureau, Entrée montre ou cache le mode debug
    if (event.key === 'Enter') {
      // dans la saisie du code, Entrée valide la saisie
      if ((event.target as Partial<HTMLInputElement> | null)?.type === 'text') {
        return;
      }
      // pendant la partie, Entrée ne doit pas en plus actionner le bouton sélectionné
      if (isPlaying()) {
        event.preventDefault();
      }
      if (!event.repeat) {
        toggleDebug();
      }
      return;
    }
    const direction = DIRECTIONS[event.key];
    if (direction === undefined || !isPlaying()) {
      return;
    }
    // la flèche ne doit pas faire défiler la page
    event.preventDefault();
    // les répétitions d'une touche tenue sont envoyées aussi : le serveur oublie la direction
    // à chaque nouveau niveau
    move(direction);
  });
}
