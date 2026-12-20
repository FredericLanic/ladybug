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

import java.io.IOException;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Optional;

/**
 * Donne le code d'accès au serveur et garde le cookie reçu. Le cookie est repris à la main :
 * le gestionnaire de cookies de Java ne renverrait pas un cookie {@code Secure} à un serveur
 * du réseau privé joint en {@code http}.
 */
public class AccessGate {

	private static final int ACCEPTED = 303;
	private static final int WRONG_CODE = 401;
	private static final int TOO_MANY_ATTEMPTS = 429;
	private static final int NO_SUCH_PAGE = 404;

	private final HttpClient http;
	private final Duration timeout;

	/**
	 * @param http    ne doit pas suivre les redirections (réglage d'origine de Java)
	 * @param timeout assez long pour le réveil d'un serveur endormi
	 */
	public AccessGate(HttpClient http, Duration timeout) {
		this.http = http;
		this.timeout = timeout;
	}

	/** Appel bloquant : à ne pas lancer depuis le fil de l'affichage. */
	public AccessResult open(ServerAddress server, String code) {
		if (code.isBlank()) {
			return new AccessResult.Granted(Optional.empty());
		}
		var request = HttpRequest.newBuilder(server.accessPage()).timeout(timeout)
		        .header("Content-Type", "application/x-www-form-urlencoded")
		        .POST(BodyPublishers.ofString("code=" + URLEncoder.encode(code, StandardCharsets.UTF_8))).build();
		try {
			return read(http.send(request, BodyHandlers.discarding()));
		} catch (IOException e) {
			return refused(AccessResult.Reason.UNREACHABLE);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			return refused(AccessResult.Reason.UNREACHABLE);
		}
	}

	private static AccessResult read(HttpResponse<Void> answer) {
		return switch (answer.statusCode()) {
		case ACCEPTED -> cookieOf(answer);
		// un serveur sans code d'accès n'a pas cette page
		case NO_SUCH_PAGE -> new AccessResult.Granted(Optional.empty());
		case WRONG_CODE -> refused(AccessResult.Reason.WRONG_CODE);
		case TOO_MANY_ATTEMPTS -> refused(AccessResult.Reason.TOO_MANY_ATTEMPTS);
		default -> refused(AccessResult.Reason.UNEXPECTED_ANSWER);
		};
	}

	private static AccessResult cookieOf(HttpResponse<Void> answer) {
		return answer.headers().firstValue("Set-Cookie").map(header -> header.split(";", 2)[0])
		        .<AccessResult>map(cookie -> new AccessResult.Granted(Optional.of(cookie)))
		        .orElseGet(() -> refused(AccessResult.Reason.UNEXPECTED_ANSWER));
	}

	private static AccessResult refused(AccessResult.Reason reason) {
		return new AccessResult.Refused(reason);
	}
}
