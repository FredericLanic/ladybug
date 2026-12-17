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

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

class MessageRateTest {
	private final Clock[] now = { Clock.fixed(Instant.parse("2026-12-17T10:00:00Z"), ZoneOffset.UTC) };
	private final Clock clock = new Clock() {
		@Override
		public Instant instant() {
			return now[0].instant();
		}

		@Override
		public ZoneId getZone() {
			return ZoneOffset.UTC;
		}

		@Override
		public Clock withZone(ZoneId zone) {
			return this;
		}
	};

	@Test
	void messagesBeyondTheCeilingAreRefusedUntilTheNextSecond() {
		var rate = new MessageRate(clock, 3);

		assertThat(rate.allow()).isTrue();
		assertThat(rate.allow()).isTrue();
		assertThat(rate.allow()).isTrue();
		assertThat(rate.allow()).isFalse();

		now[0] = Clock.offset(now[0], Duration.ofSeconds(1));

		assertThat(rate.allow()).isTrue();
	}
}
