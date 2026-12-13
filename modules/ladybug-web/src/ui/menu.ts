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
/** Le menu à gauche : ce qu'il montre sous ses boutons. */

/** La rubrique ouverte. */
type View = 'multiplayer' | 'settings' | 'credits';

type Button = Pick<HTMLButtonElement, 'ariaPressed' | 'addEventListener'>;
type Panel = Pick<HTMLElement, 'hidden'>;

export interface MenuElements {
  multiplayer: Button;
  settings: Button;
  credits: Button;
  settingsView: Panel;
  creditsView: Panel;
  /** Le niveau de départ, dans les paramètres. */
  startLevel: Pick<HTMLSelectElement, 'replaceChildren'>;
  newOption(value: string, label: string): HTMLOptionElement;
}

/** Le dernier niveau du jeu ; le serveur refuse au-delà. */
const LAST_LEVEL = 30;

export interface Menu {
  /** Met le menu à jour et dit si la salle d'attente doit être montrée. */
  render(waiting: boolean): boolean;
}

/** @param changed appelé quand la rubrique change */
export function startMenu(elements: MenuElements, changed: () => void): Menu {
  // la salle est ouverte d'entrée : le serveur y compte le navigateur dès son arrivée
  let view: View = 'multiplayer';

  const open = (next: View) => {
    view = next;
    changed();
  };
  elements.multiplayer.addEventListener('click', () => open('multiplayer'));
  elements.settings.addEventListener('click', () => open('settings'));
  elements.credits.addEventListener('click', () => open('credits'));

  elements.startLevel.replaceChildren(
    ...Array.from({ length: LAST_LEVEL }, (_, index) => elements.newOption(String(index + 1), String(index + 1))),
  );

  return {
    render(waiting) {
      elements.multiplayer.ariaPressed = String(view === 'multiplayer');
      elements.settings.ariaPressed = String(view === 'settings');
      elements.credits.ariaPressed = String(view === 'credits');
      elements.settingsView.hidden = view !== 'settings';
      elements.creditsView.hidden = view !== 'credits';
      return waiting && view === 'multiplayer';
    },
  };
}
