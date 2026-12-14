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
import type { RejectionReason } from '../protocol/messages';

/** Ce que la page annonce sous le menu : un refus du serveur, ou un échec du navigateur. */
export type Notice = RejectionReason | 'COPY_FAILED';

/** La phrase de chaque annonce. */
export const NOTICES: Record<Notice, string> = {
  UNREADABLE_MESSAGE: 'Message illisible',
  HELLO_EXPECTED: 'Bonjour attendu',
  HELLO_ALREADY_RECEIVED: 'Bonjour déjà reçu',
  OUTDATED_PAGE: 'Page périmée : recharge-la',
  SERVER_FULL: 'Serveur complet',
  PLAYER_COUNT_REFUSED: 'Nombre de joueurs refusé',
  CONFIRMATION_REFUSED: 'Confirmation refusée',
  START_IMPOSSIBLE: 'Impossible de lancer la partie',
  SETTINGS_REFUSED: 'Réglages refusés',
  CHARACTER_UNAVAILABLE: 'Personnage indisponible',
  UNKNOWN_SESSION: 'Session inconnue',
  COPY_FAILED: 'Copie impossible : sélectionne le texte à la main.',
};
