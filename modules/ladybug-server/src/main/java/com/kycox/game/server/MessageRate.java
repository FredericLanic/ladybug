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
package com.kycox.game.server;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

/**
 * Compte les messages d'un navigateur : au-delà du plafond dans la même
 * seconde, il est coupé. Un clavier qui répète ses touches reste très en dessous.
 */
final class MessageRate {
	private static final Duration WINDOW = Duration.ofSeconds(1);

	private final Clock clock;
	private final int maxPerSecond;
	private Instant windowStart = Instant.EPOCH;
	private int count;

	MessageRate(Clock clock, int maxPerSecond) {
		this.clock = clock;
		this.maxPerSecond = maxPerSecond;
	}

	/** Vrai si ce message est encore dans le plafond. */
	synchronized boolean allow() {
		var now = clock.instant();
		if (!now.isBefore(windowStart.plus(WINDOW))) {
			windowStart = now;
			count = 0;
		}
		count++;
		return count <= maxPerSecond;
	}
}
