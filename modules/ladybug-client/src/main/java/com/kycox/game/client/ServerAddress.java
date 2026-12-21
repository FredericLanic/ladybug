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

import java.net.URI;

/** L'adresse du serveur : la page en HTTP et le WebSocket de la partie s'en déduisent. */
public record ServerAddress(URI web) {

	private static final String SECURE = "https";
	private static final String PLAIN = "http";

	/**
	 * @param text ce que la personne a réglé ; sans schéma, {@code https} : la connexion en
	 *             clair ne se fait que si l'adresse le demande
	 */
	public static ServerAddress of(String text) {
		var complete = text.strip();
		if (!complete.contains("://")) {
			complete = SECURE + "://" + complete;
		}
		var uri = URI.create(complete);
		var scheme = uri.getScheme();
		if (uri.getHost() == null || !SECURE.equals(scheme) && !PLAIN.equals(scheme)) {
			throw new IllegalArgumentException("Adresse de serveur refusée : " + text);
		}
		return new ServerAddress(uri);
	}

	/**
	 * Le lien à donner à un invité : la page du serveur, qui rejoint la session de ce code (même lien que la page
	 * web).
	 */
	public String invitationFor(String code) {
		return web.getScheme() + "://" + web.getRawAuthority() + "/?session=" + code;
	}

	URI accessPage() {
		return web.resolve("/access");
	}

	URI gameSocket() {
		var scheme = SECURE.equals(web.getScheme()) ? "wss" : "ws";
		return URI.create(scheme + "://" + web.getRawAuthority() + "/game");
	}
}
