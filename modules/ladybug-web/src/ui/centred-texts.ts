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
/** Les textes au milieu du niveau : les étapes du départ, puis le texte d'entre deux écrans. */
import type { Session } from '../game/session';
import { announcement, openingText } from './announcement';

export interface CentredTextElements {
  /** Les étapes du départ (niveau, « Prêt ? », 3, 2, 1), au milieu du niveau. */
  countdown: Pick<HTMLElement, 'textContent' | 'hidden'>;
  /** Le texte d'entre deux écrans, au milieu du niveau lui aussi. */
  announcement: Pick<HTMLElement, 'textContent' | 'hidden'>;
}

// les étapes du départ passent avant le texte d'entre deux écrans ; la perte de la liaison, avant tout
export function showCentredTexts(elements: CentredTextElements, session: Session): void {
  const step = openingText(session.opening, session.numLevel);
  elements.countdown.hidden = step === '' || session.lost;
  elements.countdown.textContent = step;
  const lines = announcement(session.status, session.numLevel, session.score);
  elements.announcement.hidden = lines.length === 0 || step !== '' || session.lost;
  elements.announcement.textContent = lines.join('\n');
}
