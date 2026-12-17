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
package com.kycox.game.server.access;

import java.util.Locale;

import org.springframework.web.util.HtmlUtils;

/**
 * La page qui demande le code. Elle tient toute seule : le reste du front est
 * fermé tant que le code n'est pas donné.
 */
final class AccessPage {

	/** Ce que la page a à dire après un essai. */
	enum Notice {
		NONE("", ""), WRONG_CODE("Wrong code.", "Code incorrect."),
		TOO_MANY_ATTEMPTS("Too many attempts. Try again in a minute.",
		        "Trop d’essais. Réessayez dans une minute.");

		private final String english;
		private final String french;

		Notice(String english, String french) {
			this.english = english;
			this.french = french;
		}
	}

	private AccessPage() {
	}

	/**
	 * @param session code de session de l'invitation, déjà vérifié, ou vide
	 */
	static String html(Locale locale, String session, Notice notice) {
		var french = Locale.FRENCH.getLanguage().equals(locale.getLanguage());
		return """
		        <!DOCTYPE html>
		        <html lang="%s">
		        <head>
		        <meta charset="utf-8">
		        <meta name="viewport" content="width=device-width, initial-scale=1">
		        <title>Ladybug by Kycox</title>
		        <style>
		        body { background: #000; color: #fff; font-family: sans-serif; text-align: center; margin-top: 20vh; }
		        input, button { font-size: 1.2rem; padding: 0.4rem 0.8rem; }
		        </style>
		        </head>
		        <body>
		        <h1>Ladybug</h1>
		        <form method="post" action="/access">
		        <input type="hidden" name="session" value="%s">
		        <label for="code">%s</label>
		        <input type="password" id="code" name="code" autocomplete="current-password" required autofocus>
		        <button type="submit">%s</button>
		        </form>
		        <p role="alert">%s</p>
		        </body>
		        </html>
		        """.formatted(french ? "fr" : "en", HtmlUtils.htmlEscape(session), french ? "Code d’accès" : "Access code",
		        french ? "Entrer" : "Enter", french ? notice.french : notice.english);
	}
}
