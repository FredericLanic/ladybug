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
/** L'image d'un personnage dans la salle : les mêmes images que dans le niveau, superposées. */
import type { GhostColor, LadybugSeat } from '../protocol/messages';
import { colorFolder, type ImageName } from '../render/images';
import { GHOST_BODIES } from '../render/scene';

export type GhostColors = Record<string, GhostColor>;

/** Les images à empiler ; aucune tant que la couleur du fantôme n'est pas connue. */
export function portraitOf(character: string, colors: GhostColors, ladybugs: LadybugSeat[] = []): ImageName[] {
  const ladybug = ladybugs.find((seat) => seat.name === character);
  if (ladybug !== undefined) {
    return [`${colorFolder(ladybug.color)}/ladybug-right`];
  }
  if (character === 'Ladybug') {
    return ['blue/ladybug-right'];
  }
  const color = colors[character];
  return color === undefined ? [] : [GHOST_BODIES[color], 'eyesRight', 'hat'];
}
