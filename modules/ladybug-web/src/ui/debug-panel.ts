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
/** Le panneau du mode debug (PageLeftView) : l'état de chaque personnage, en texte. */
import type { Frame, Position } from '../protocol/messages';

const at = ({ x, y }: Position) => `${Math.round(x)},${Math.round(y)}`;

/** Le texte du panneau ; `playout` dit l'état du tampon de lecture (rien sans tampon). */
export function describeDebug(frame: Frame, playout = ''): string {
  const { ladybugs, ghosts } = frame;
  return [
    ...(playout === '' ? [] : [[playout]]),
    ...ladybugs.map((ladybug) => [
      ladybug.name,
      `pos: ${at(ladybug.position)}`,
      `vue: ${at(ladybug.viewDirection)}`,
      `vitesse: ${ladybug.speedIndex}`,
    ]),
    ...ghosts.map((ghost) => [
      ghost.name,
      `pos: ${at(ghost.position)}`,
      `état: ${ghost.status}`,
      `vitesse: ${ghost.speedIndex}`,
      `style: ${ghost.moveStyle}`,
    ]),
  ]
    .map((lines) => lines.join('\n  '))
    .join('\n');
}
