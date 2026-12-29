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
/** Le menu à gauche : ses boutons, et ce qu'il montre dessous. */
import type { Place } from '../game/session';
import { t } from '../i18n/language';
import type { GameSettings } from '../protocol/messages';

/** La rubrique ouverte ; « play » : le jeu, solo ou à plusieurs selon la partie. */
type View = 'play' | 'settings' | 'credits';

type Button = Pick<HTMLButtonElement, 'ariaPressed' | 'addEventListener'>;
type Lockable = Button & Pick<HTMLButtonElement, 'disabled'>;
type Panel = Pick<HTMLElement, 'hidden'>;

export interface MenuElements {
  solo: Button & Pick<HTMLButtonElement, 'disabled' | 'textContent'>;
  multiplayer: Button & Pick<HTMLButtonElement, 'disabled'>;
  settings: Lockable;
  credits: Button;
  /** « Quitter », montré seulement dans une partie privée. */
  quit: Pick<HTMLButtonElement, 'hidden' | 'disabled' | 'addEventListener'>;
  settingsView: Panel;
  creditsView: Panel;
  /** Les réglages, dans les paramètres. */
  litLamp: Pick<HTMLInputElement, 'checked' | 'addEventListener'>;
  startLevel: Pick<HTMLSelectElement, 'value' | 'replaceChildren' | 'addEventListener'>;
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
  /** Les réglages ne se changent pas : partie lancée, ou session organisée par un autre. */
  locked: boolean;
}

/** Les demandes faites au serveur par les boutons du menu. */
export interface MenuActions {
  playSolo(): void;
  leave(): void;
  /** Un réglage de « Paramètres » a changé. */
  settingsChanged(): void;
}

export interface Menu {
  /** Met le menu à jour et dit si la rubrique « Multijoueur » doit être montrée. */
  render(state: MenuState): boolean;
  /** Les réglages choisis dans « Paramètres ». */
  settings(): GameSettings;
  /** « Paramètres » ou « Crédits » sont ouverts, à la place du jeu. */
  isPanelOpen(): boolean;
  /** Revient au jeu. */
  closePanel(): void;
}

/** @param changed appelé quand la rubrique change */
export function startMenu(elements: MenuElements, changed: () => void, actions: MenuActions): Menu {
  // la salle est ouverte d'entrée : le serveur y compte le navigateur dès son arrivée
  let view: View = 'play';

  const open = (next: View) => {
    view = next;
    changed();
  };
  elements.solo.addEventListener('click', () => {
    open('play');
    actions.playSolo();
  });
  elements.multiplayer.addEventListener('click', () => open('play'));
  elements.quit.addEventListener('click', () => {
    open('play');
    actions.leave();
  });
  elements.settings.addEventListener('click', () => open('settings'));
  elements.credits.addEventListener('click', () => open('credits'));

  elements.litLamp.addEventListener('change', () => actions.settingsChanged());
  elements.startLevel.addEventListener('change', () => actions.settingsChanged());

  elements.startLevel.replaceChildren(
    ...Array.from({ length: LAST_LEVEL }, (_, index) => elements.newOption(String(index + 1), String(index + 1))),
  );

  return {
    render({ connected, place, pending, over, locked }) {
      if (locked && view === 'settings') {
        view = 'play';
      }
      const playing = view === 'play';
      const solo = place === 'solo';
      elements.solo.ariaPressed = String(playing && solo);
      // pendant sa partie, un second clic la remplacerait par une neuve
      elements.solo.disabled = !connected || pending || place === 'session' || (solo && !over);
      elements.solo.textContent = t(solo && over ? 'playAgain' : 'solo');
      elements.multiplayer.ariaPressed = String(playing && !solo);
      // on sort de sa partie par « Quitter », pas par un clic de trop
      elements.multiplayer.disabled = solo;
      elements.quit.hidden = place === 'shared';
      elements.quit.disabled = !connected || pending;
      elements.settings.ariaPressed = String(view === 'settings');
      elements.settings.disabled = locked;
      elements.credits.ariaPressed = String(view === 'credits');
      elements.settingsView.hidden = view !== 'settings';
      elements.creditsView.hidden = view !== 'credits';
      return playing && !solo;
    },
    settings() {
      return { litLamp: elements.litLamp.checked, startLevel: Number(elements.startLevel.value) };
    },
    isPanelOpen: () => view !== 'play',
    closePanel: () => open('play'),
  };
}
