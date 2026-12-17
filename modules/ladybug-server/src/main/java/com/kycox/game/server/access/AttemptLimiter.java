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

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

/**
 * Plafonne les codes faux, tous visiteurs confondus : derrière un proxy, leurs
 * adresses ne sont pas fiables. Le plafond se rouvre au bout d'une minute.
 */
final class AttemptLimiter {
	static final int MAX_FAILURES = 30;
	static final Duration WINDOW = Duration.ofMinutes(1);

	private final Clock clock;
	private Instant windowStart = Instant.EPOCH;
	private int failures;

	AttemptLimiter(Clock clock) {
		this.clock = clock;
	}

	synchronized boolean isExhausted() {
		forgetOldFailures();
		return failures >= MAX_FAILURES;
	}

	synchronized void recordFailure() {
		forgetOldFailures();
		failures++;
	}

	private void forgetOldFailures() {
		var now = clock.instant();
		if (!now.isBefore(windowStart.plus(WINDOW))) {
			windowStart = now;
			failures = 0;
		}
	}
}
