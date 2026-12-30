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
package com.kycox.game.menu;

/** Où en est la connexion au serveur en ligne, telle que le menu la montre. */
public enum OnlineProgress {
	/** La connexion est en cours : un serveur endormi peut mettre plus d'une minute à se réveiller. */
	CONNECTING,
	/** Le serveur tarde à répondre : sans doute endormi, il se réveille. */
	WAKING_UP,
	/** Connecté, dans la session demandée. */
	CONNECTED,
	/** Aucune adresse de serveur n'est réglée sur ce poste. */
	NOT_CONFIGURED,
	/** Le serveur exige un code d'accès et aucun n'est réglé sur ce poste. */
	ACCESS_CODE_REQUIRED,
	/** Le code d'accès du serveur est refusé. */
	WRONG_ACCESS_CODE,
	/** Trop de codes faux : le serveur demande d'attendre. */
	TOO_MANY_ATTEMPTS,
	/** Le serveur ne répond pas, ou la liaison a été coupée. */
	UNREACHABLE,
	/** Le serveur répond autre chose que ce que le jeu attend. */
	UNEXPECTED_ANSWER,
	/** Le serveur parle une autre version du protocole : il faut mettre le jeu à jour. */
	OUTDATED,
	/** Le serveur n'a plus de place pour une partie. */
	SERVER_FULL,
	/** Aucune session ne porte ce code. */
	UNKNOWN_SESSION;

	/** @return vrai si la connexion a échoué : le menu propose alors de revenir en arrière */
	public boolean isFailure() {
		return this != CONNECTING && this != WAKING_UP && this != CONNECTED;
	}
}
