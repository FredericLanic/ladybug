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
/** Le menu : ses boutons, et la rubrique ouverte sous l'un d'eux. */
import type { Place } from '../game/session';
import { t } from '../i18n/language';
import type { GameSettings } from '../protocol/messages';

/** Ce qui peut s'ouvrir sous un bouton du menu. */
type Section = 'multiplayer' | 'settings' | 'credits';

type Button = Pick<HTMLButtonElement, 'ariaPressed' | 'addEventListener'>;
type Panel = Pick<HTMLElement, 'hidden'>;

export interface MenuElements {
  solo: Button & Pick<HTMLButtonElement, 'disabled' | 'textContent'>;
  multiplayer: Button;
  settings: Button;
  credits: Button;
  settingsView: Panel;
  creditsView: Panel;
  /** Les réglages, dans les paramètres. */
  litLamp: Pick<HTMLInputElement, 'checked'>;
  startLevel: Pick<HTMLSelectElement, 'value' | 'replaceChildren'>;
  newOption(value: string, label: string): HTMLOptionElement;
}

/** Le dernier niveau du jeu ; le serveur refuse au-delà. */
const LAST_LEVEL = 30;

/** Ce que la page sait et dont le menu dépend. */
export interface MenuState {
  connected: boolean;
  /** La partie où se trouve ce navigateur. */
  place: Place;
  /** Un changement de partie est demandé, sans réponse pour l'instant. */
  pending: boolean;
  /** La partie solo est finie : on peut la rejouer. */
  over: boolean;
}

/** Les demandes faites au serveur par les boutons du menu. */
export interface MenuActions {
  playSolo(): void;
  /** Retourne à la partie commune. */
  leave(): void;
}

export interface Menu {
  /** Met le menu à jour et dit si la rubrique « Multijoueur » doit être montrée. */
  render(state: MenuState): boolean;
  /** Les réglages choisis dans « Paramètres ». */
  settings(): GameSettings;
  /** « Retour » : referme la rubrique ouverte ; dans une session, la quitte. */
  back(): void;
  /** Referme la rubrique sans rien quitter. */
  close(): void;
}

/** @param changed appelé quand la rubrique change */
export function startMenu(elements: MenuElements, changed: () => void, actions: MenuActions): Menu {
  let opened: Section | null = null;
  let place: Place = 'shared';

  /** Change de rubrique. La salle d'une session se quitte avec sa rubrique, et le solo pour le multijoueur. */
  const show = (next: Section | null) => {
    const leaving = place === 'session' || (place === 'solo' && next === 'multiplayer');
    opened = next;
    if (leaving) {
      actions.leave();
    }
    changed();
  };
  const toggle = (section: Section) => show(opened === section ? null : section);

  elements.solo.addEventListener('click', () => {
    opened = null;
    actions.playSolo();
    changed();
  });
  elements.multiplayer.addEventListener('click', () => toggle('multiplayer'));
  elements.settings.addEventListener('click', () => toggle('settings'));
  elements.credits.addEventListener('click', () => toggle('credits'));

  elements.startLevel.replaceChildren(
    ...Array.from({ length: LAST_LEVEL }, (_, index) => elements.newOption(String(index + 1), String(index + 1))),
  );

  const close = () => {
    opened = null;
    changed();
  };

  return {
    render(state) {
      place = state.place;
      // une session, même rejointe par un lien d'invitation, se montre sous « Multijoueur »
      if (place === 'session') {
        opened = 'multiplayer';
      }
      const solo = place === 'solo';
      elements.solo.ariaPressed = String(solo && opened === null);
      // pendant sa partie, un second clic la remplacerait par une neuve
      elements.solo.disabled = !state.connected || state.pending || (solo && !state.over);
      elements.solo.textContent = t(solo && state.over ? 'playAgain' : 'solo');
      elements.multiplayer.ariaPressed = String(opened === 'multiplayer');
      elements.settings.ariaPressed = String(opened === 'settings');
      elements.credits.ariaPressed = String(opened === 'credits');
      elements.settingsView.hidden = opened !== 'settings';
      elements.creditsView.hidden = opened !== 'credits';
      return opened === 'multiplayer';
    },
    settings() {
      return { litLamp: elements.litLamp.checked, startLevel: Number(elements.startLevel.value) };
    },
    back() {
      if (opened !== null) {
        show(null);
      }
    },
    close,
  };
}
