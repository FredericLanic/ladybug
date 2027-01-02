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
/** L'invitation à une session : son code, son lien, et leurs boutons de copie. */
import { isLaunched, isOrganizer, type Session } from '../game/session';

/** Le temps pendant lequel l'icône de copie reste une coche. */
const COPIED_MS = 1500;

type CopyButton = Pick<HTMLButtonElement, 'addEventListener'> & { classList: Pick<DOMTokenList, 'add' | 'remove'> };

export interface InviteElements {
  /** Dans une session : le code et le lien à donner aux invités. */
  invite: Pick<HTMLElement, 'hidden'>;
  sessionCode: Pick<HTMLElement, 'textContent'>;
  link: Pick<HTMLElement, 'textContent'>;
  copyCode: CopyButton;
  copyLink: CopyButton;
  /** Met un texte dans le presse-papiers ; faux s'il n'a pas pu. */
  copy(text: string): Promise<boolean>;
}

export interface Invite {
  /** @param multiplayer la rubrique « Multijoueur » est ouverte */
  show(session: Session, multiplayer: boolean): void;
}

/**
 * @param origin l'adresse du serveur, début du lien d'invitation
 * @param copyFailed appelé quand le presse-papiers refuse le texte
 */
export function createInvite(elements: InviteElements, origin: string, copyFailed: () => void): Invite {
  const copies = (button: CopyButton, shown: Pick<HTMLElement, 'textContent'>) => {
    button.addEventListener('click', async () => {
      if (await elements.copy(shown.textContent ?? '')) {
        button.classList.add('done');
        setTimeout(() => button.classList.remove('done'), COPIED_MS);
      } else {
        copyFailed();
      }
    });
  };
  copies(elements.copyCode, elements.sessionCode);
  copies(elements.copyLink, elements.link);

  return {
    show(session, multiplayer) {
      // le code ne sert qu'à inviter : seul l'organisateur le voit, avant de lancer la partie
      elements.invite.hidden =
        !multiplayer || session.place !== 'session' || !isOrganizer(session) || isLaunched(session) || session.code === '';
      elements.sessionCode.textContent = session.code;
      elements.link.textContent = `${origin}/?session=${session.code}`;
    },
  };
}
