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
/** Quand la manette vibre : les mêmes moments qu'au bureau, pour mon personnage seulement. */
import type { Frame } from '../protocol/messages';

const LONG_MS = 100;
const SHORT_MS = 50;

/** La durée de la vibration de cette image ; 0 : aucune. */
export function rumbleMillis(frame: Frame, character: string): number {
  const ladybug = frame.ladybugs.find(({ name }) => name === character);
  // un fantôme repris par l'ordinateur n'est plus dans les mains du joueur
  const ghost = frame.ghosts.find(({ name, computed }) => name === character && !computed);
  if (ladybug?.eatenAMegaPoint || ghost?.dying) {
    return LONG_MS;
  }
  return ladybug?.toBeTeleported || ghost?.toBeTeleported ? SHORT_MS : 0;
}
