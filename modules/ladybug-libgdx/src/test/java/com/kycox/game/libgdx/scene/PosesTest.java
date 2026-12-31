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

import static com.kycox.game.libgdx.scene.Snapshots.ladybug;
import static com.kycox.game.libgdx.scene.Snapshots.pixels;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.constant.ladybug.LadybugStatus;
import com.kycox.game.snapshot.LadybugSnapshot;

class PosesTest {
	private final Poses poses = new Poses();
	private final List<LadybugSnapshot> walking = List.of(ladybug(pixels(0)));
	private final List<LadybugSnapshot> dying = List.of(ladybug(pixels(0), LadybugStatus.DYING, false));

	@Test
	@DisplayName("en marche, la bouche n'utilise que la boule pleine, up1 et up2")
	void theMouthUsesOnlyThreeImages() {
		var shown = java.util.stream.LongStream.range(0, 10).mapToObj(step -> poses
		        .at(walking, step * Poses.POSE_MS).ladybugPoses().get("Ladybug")).distinct().toList();

		assertThat(shown).containsExactlyInAnyOrder("ladybug", "ladybugUp1", "ladybugUp2");
	}

	@Test
	@DisplayName("l'agonie dure le temps du son, puis Ladybug disparaît")
	void theAgonyLastsAsLongAsItsSound() {
		poses.receive(dying, 5000);

		assertThat(poses.at(dying, 5000).ladybugPoses()).containsEntry("Ladybug", "ladybug");
		assertThat(poses.at(dying, 5999).ladybugPoses()).containsEntry("Ladybug", "ladybugUp9");
		assertThat(poses.at(dying, 6000).ladybugPoses()).isEmpty();
	}

	@Test
	@DisplayName("revenue en jeu, Ladybug marche de nouveau")
	void aRevivedLadybugWalksAgain() {
		poses.receive(dying, 0);
		poses.receive(walking, 40);

		assertThat(poses.at(walking, 9999).ladybugPoses()).containsKey("Ladybug");
	}

	@Test
	@DisplayName("une horloge négative, permise par System.nanoTime, ne fait rien planter")
	void aNegativeClockIsAccepted() {
		var animation = poses.at(walking, -Poses.POSE_MS);

		assertThat(animation.ladybugPoses()).containsEntry("Ladybug", "ladybug");
		assertThat(animation.offBeat()).isTrue();
	}

	@Test
	@DisplayName("un temps sur deux, et une pulsation de 0 à 1")
	void blinkingAndPulsing() {
		assertThat(poses.at(walking, 0).offBeat()).isFalse();
		assertThat(poses.at(walking, Poses.POSE_MS).offBeat()).isTrue();
		assertThat(poses.at(walking, 0).pulse()).isZero();
		assertThat(poses.at(walking, 250).pulse()).isEqualTo(1);
	}
}
