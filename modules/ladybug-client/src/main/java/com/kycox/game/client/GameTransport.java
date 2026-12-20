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
package com.kycox.game.client;

/** La liaison avec le serveur : du texte dans les deux sens. */
public interface GameTransport {

	void send(String text);

	void close();

	/** Prévenu de ce qui arrive, depuis les fils du réseau. */
	interface Listener {

		void received(String text);

		/** La liaison est rompue sans qu'on l'ait demandé. */
		void lost();
	}
}
