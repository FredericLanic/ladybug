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

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Duration;
import java.util.Base64;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * Vérifie le code d'accès et signe la valeur du cookie donné en échange.
 *
 * <p>La clé de signature vient du code : un redémarrage garde les joueurs
 * connectés, un changement de code les déconnecte tous.
 */
final class AccessTokens {
	static final Duration LIFETIME = Duration.ofDays(30);
	private static final String ALGORITHM = "HmacSHA256";

	private final byte[] code;
	private final Clock clock;

	AccessTokens(String code, Clock clock) {
		this.code = code.getBytes(StandardCharsets.UTF_8);
		this.clock = clock;
	}

	boolean matches(String candidate) {
		return candidate != null && MessageDigest.isEqual(code, candidate.getBytes(StandardCharsets.UTF_8));
	}

	/** Une valeur « échéance.signature », valable {@link #LIFETIME}. */
	String issue() {
		var expiry = Long.toString(clock.instant().plus(LIFETIME).getEpochSecond());
		return expiry + '.' + sign(expiry);
	}

	boolean isValid(String token) {
		var dot = token.indexOf('.');
		if (dot < 0) {
			return false;
		}
		var expiry = token.substring(0, dot);
		var signature = token.substring(dot + 1).getBytes(StandardCharsets.UTF_8);
		if (!MessageDigest.isEqual(sign(expiry).getBytes(StandardCharsets.UTF_8), signature)) {
			return false;
		}
		// signée par nous : c'est bien un nombre
		return Long.parseLong(expiry) > clock.instant().getEpochSecond();
	}

	private String sign(String text) {
		try {
			var mac = Mac.getInstance(ALGORITHM);
			mac.init(new SecretKeySpec(code, ALGORITHM));
			return Base64.getUrlEncoder().withoutPadding()
			        .encodeToString(mac.doFinal(text.getBytes(StandardCharsets.UTF_8)));
		} catch (GeneralSecurityException e) {
			throw new IllegalStateException(ALGORITHM + " is missing", e);
		}
	}
}
