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
package com.kycox.game.protocol;

/**
 * Pourquoi le serveur refuse une connexion ou une demande. Le serveur n'envoie que
 * ce code : chaque client écrit la phrase dans la langue de son joueur.
 */
public enum RejectionReason {
	/** Le message reçu n'a pas pu être lu. */
	UNREADABLE_MESSAGE,
	/** Un message est arrivé avant le bonjour. */
	HELLO_EXPECTED,
	/** Le bonjour a été envoyé une seconde fois. */
	HELLO_ALREADY_RECEIVED,
	/** La page parle une autre version du protocole : elle est à recharger. */
	OUTDATED_PAGE,
	/** Plus aucune partie ne peut être ouverte. */
	SERVER_FULL,
	PLAYER_COUNT_REFUSED,
	CONFIRMATION_REFUSED,
	START_IMPOSSIBLE,
	SETTINGS_REFUSED,
	CHARACTER_UNAVAILABLE,
	LADYBUG_COUNT_REFUSED,
	COLOR_REFUSED,
	PILOT_REFUSED,
	UNKNOWN_SESSION
}
