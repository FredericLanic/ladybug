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
package com.kycox.game.libgdx.scene;

import static com.kycox.game.libgdx.scene.Snapshots.inGame;
import static com.kycox.game.libgdx.scene.Snapshots.ladybug;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.tools.Position;

class MotionTest {
	private static final long MS = TimeUnit.MILLISECONDS.toNanos(1);
	private static final String KEY = Motion.ladybugKey("Ladybug");

	private final Motion motion = new Motion();

	private void receive(int x, long milliseconds) {
		motion.receive(inGame(ladybug(new Position(x, 0))), milliseconds * MS);
	}

	@Test
	@DisplayName("entre deux battements, le personnage est entre ses deux places")
	void aCharacterGlidesBetweenTwoBeats() {
		receive(48, 0);
		receive(60, 40);

		assertThat(motion.at(KEY, 40 * MS).x()).isEqualTo(48);
		assertThat(motion.at(KEY, 60 * MS).x()).isEqualTo(54);
		assertThat(motion.at(KEY, 500 * MS).x()).isEqualTo(60);
	}

	@Test
	@DisplayName("au-delà d'un pas, il a sauté : pas de glissement")
	void aTeleportedCharacterJumps() {
		receive(48, 0);
		receive(200, 40);

		assertThat(motion.at(KEY, 41 * MS).x()).isEqualTo(200);
	}

	@Test
	@DisplayName("un battement en avance repart de ce qui est à l'écran")
	void anEarlyBeatStartsFromWhatIsShown() {
		receive(0, 0);
		receive(12, 40);
		receive(24, 60);

		assertThat(motion.at(KEY, 60 * MS).x()).isEqualTo(6);
	}

	@Test
	@DisplayName("d'un écran à l'autre, rien ne glisse")
	void nothingGlidesFromOneScreenToAnother() {
		motion.receive(Snapshots.opening(com.kycox.game.snapshot.OpeningStep.ONE), 0);
		receive(8, 40);

		assertThat(motion.at(KEY, 41 * MS).x()).isEqualTo(8);
		assertThat(motion.target().isInGame()).isTrue();
	}
}
