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
import { onLanguageChange, t } from '../i18n/language';

/** Le bouton qui coupe le son ; le choix est retenu d'une visite à l'autre. */
const KEY = 'ladybug.muted';

export type MuteButton = Pick<HTMLButtonElement, 'addEventListener' | 'textContent' | 'title' | 'ariaLabel'>;

export function startMute(button: MuteButton, storage: () => Storage, apply: (muted: boolean) => void): void {
  let muted = false;
  // le stockage peut être interdit (navigation privée) : le bouton marche quand même
  try {
    muted = storage().getItem(KEY) === 'true';
  } catch {
    muted = false;
  }

  const show = () => {
    const label = t(muted ? 'unmute' : 'mute');
    button.textContent = muted ? '🔇' : '🔊';
    button.title = label;
    button.ariaLabel = label;
    apply(muted);
  };

  button.addEventListener('click', () => {
    muted = !muted;
    try {
      storage().setItem(KEY, String(muted));
    } catch {
      // le choix ne vaudra que pour cette visite
    }
    show();
  });
  onLanguageChange(show);
  show();
}
