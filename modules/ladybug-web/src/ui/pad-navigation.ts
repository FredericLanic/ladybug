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
/** Le menu et la salle à la manette : un élément est sélectionné, la croix en change. */
import type { MoveDirection } from '../protocol/messages';

/** Un bouton, une case ou une liste ; seules les listes ont des options. */
export type PadControl = Pick<HTMLElement, 'click' | 'focus' | 'dispatchEvent'> & {
  classList: Pick<DOMTokenList, 'add' | 'remove'>;
  value?: string;
  options?: ArrayLike<{ value: string }>;
};

export interface PadNavigation {
  /** Haut et bas changent d'élément ; gauche et droite, la valeur d'une liste. */
  go(direction: MoveDirection): void;
  /** Actionne l'élément sélectionné. */
  activate(): void;
}

/** Le style de l'élément sélectionné : après un clic de souris, « :focus-visible » ne suffit pas. */
const SELECTED = 'pad-selected';

/** Ce que la manette peut atteindre : sans clavier, ni saisie du code, ni copie. */
const REACHABLE = 'aside button:not(.copy), aside select, aside input[type="checkbox"]';

/** Les éléments actifs et visibles, dans l'ordre de la page. */
export function reachableControls(root: Pick<ParentNode, 'querySelectorAll'>): PadControl[] {
  return [...root.querySelectorAll<HTMLButtonElement | HTMLSelectElement | HTMLInputElement>(REACHABLE)].filter(
    (control) => !control.disabled && control.closest('[hidden]') === null,
  );
}

/**
 * @param controls les éléments que la page montre à cet instant
 * @param isFree faux pour une valeur que le serveur refuserait, à sauter
 */
export function createPadNavigation(
  controls: () => PadControl[],
  isFree: (control: PadControl, value: string) => boolean,
): PadNavigation {
  let selected: PadControl | null = null;
  // l'élément actionné disparaît souvent : on reprend à la même place
  let place = 0;

  const select = (shown: PadControl[], index: number) => {
    selected?.classList.remove(SELECTED);
    place = index;
    selected = shown[index];
    selected.classList.add(SELECTED);
    selected.focus();
  };

  /** L'élément sélectionné ; s'il n'est plus là, en montre un autre et ne rend rien. */
  const current = (shown: PadControl[]): PadControl | null => {
    if (selected !== null && shown.includes(selected)) {
      return selected;
    }
    if (shown.length > 0) {
      select(shown, Math.min(place, shown.length - 1));
    }
    return null;
  };

  const changeValue = (list: PadControl, step: number) => {
    const values = Array.from(list.options ?? [], (option) => option.value).filter(
      (value) => value === list.value || isFree(list, value),
    );
    if (values.length < 2) {
      return;
    }
    list.value = values[(values.indexOf(list.value ?? '') + step + values.length) % values.length];
    // changée par le programme, une liste ne prévient personne
    list.dispatchEvent(new Event('change'));
  };

  return {
    go(direction) {
      const shown = controls();
      const control = current(shown);
      if (control === null) {
        return;
      }
      if (direction === 'LEFT' || direction === 'RIGHT') {
        changeValue(control, direction === 'RIGHT' ? 1 : -1);
        return;
      }
      const step = direction === 'DOWN' ? 1 : -1;
      select(shown, (shown.indexOf(control) + step + shown.length) % shown.length);
    },
    activate() {
      const control = current(controls());
      if (control?.options === undefined) {
        control?.click();
      } else {
        changeValue(control, 1);
      }
    },
  };
}
