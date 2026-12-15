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
 * Ce qu'un message de type {@link ServerMessage.Notice} annonce à un joueur. Le
 * serveur n'envoie que ce code : chaque client écrit la phrase dans la langue de
 * son joueur.
 */
public enum NoticeCode {
	/** Son fantôme n'a plus de vie : l'ordinateur le reprend, jusqu'à ce qu'un fantôme attrape un Ladybug. */
	GHOST_TAKEN_OVER,
	/** Son fantôme a regagné une vie : il reprend la main. */
	GHOST_RETURNED
}
