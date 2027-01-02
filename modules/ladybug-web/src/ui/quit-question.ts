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
/** La question « Quitter ? » posée pendant la partie : la poser, la retirer, la confirmer. */

export interface QuitQuestionElements {
  /** La question posée par Échap ou ⧉ pendant la partie, et ses deux réponses. */
  confirm: Pick<HTMLElement, 'hidden'>;
  confirmYes: Pick<HTMLButtonElement, 'addEventListener' | 'focus'>;
  confirmNo: Pick<HTMLButtonElement, 'addEventListener'>;
}

export interface QuitQuestion {
  isOpen(): boolean;
  /** Pose la question, s'il y a une partie à quitter. */
  ask(): void;
  /** Répond « Non », ou retire une question devenue sans objet. */
  dismiss(): void;
  /** Répond « Oui ». */
  confirm(): void;
}

/**
 * @param mayAsk vrai quand il y a une partie à quitter
 * @param quit quitte la partie
 */
export function createQuitQuestion(elements: QuitQuestionElements, mayAsk: () => boolean, quit: () => void): QuitQuestion {
  const dismiss = () => {
    elements.confirm.hidden = true;
  };
  const confirm = () => {
    dismiss();
    quit();
  };
  elements.confirmYes.addEventListener('click', confirm);
  elements.confirmNo.addEventListener('click', dismiss);

  return {
    isOpen: () => !elements.confirm.hidden,
    ask() {
      if (mayAsk()) {
        elements.confirm.hidden = false;
        elements.confirmYes.focus();
      }
    },
    dismiss,
    confirm,
  };
}
