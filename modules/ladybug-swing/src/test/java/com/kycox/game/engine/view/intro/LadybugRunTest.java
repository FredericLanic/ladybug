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
package com.kycox.game.engine.view.intro;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.util.stream.LongStream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.kycox.game.tools.GameMainConstants;

class LadybugRunTest {
	private static final long STILL_ON_THE_I = 6400;

	private static LadybugPose at(long time) {
		return LadybugRun.poseAt(time).orElseThrow();
	}

	@Test
	@DisplayName("Ladybug n'est pas là avant son entrée")
	void sheIsNotThereBeforeHerEntrance() {
		assertThat(LadybugRun.poseAt(IntroTimeline.LADYBUG_ENTERS - 1)).isEmpty();
		assertThat(LadybugRun.poseAt(IntroTimeline.LADYBUG_ENTERS)).isPresent();
	}

	@Test
	@DisplayName("Elle se déplace sans jamais sauter d'un endroit à l'autre")
	void sheNeverTeleports() {
		LongStream.range(IntroTimeline.LADYBUG_ENTERS, IntroTimeline.END).forEach(time -> {
			var here = at(time);
			var next = at(time + 1);
			assertThat(Math.hypot(next.x() - here.x(), next.y() - here.y())).as("à %d ms", time).isLessThan(3);
		});
	}

	@Test
	@DisplayName("Elle regarde où elle va : en bas en tombant, à gauche en haut du C, à droite en bas")
	void sheLooksWhereSheGoes() {
		assertThat(at(1400).heading()).isEqualTo(GameMainConstants.POINT_DOWN);
		assertThat(at(1850).heading()).isEqualTo(GameMainConstants.POINT_UP);
		assertThat(at(2000).heading()).isEqualTo(GameMainConstants.POINT_LEFT);
		assertThat(at(2750).heading()).isEqualTo(GameMainConstants.POINT_RIGHT);
	}

	@ParameterizedTest(name = "à {0} ms, sur {1}")
	@CsvSource({ "4230, L", "4730, K", "5280, I", "5790, I" })
	@DisplayName("Au milieu de chaque rebond, la lettre est au plus bas et Ladybug posée dessus")
	void sheBouncesOnTheLetters(long time, LogoLetter letter) {
		var press = LadybugRun.pressAt(time).orElseThrow();
		var ladybug = at(time);

		assertThat(press.letter()).isEqualTo(letter);
		assertThat(press.weight()).isCloseTo(1, within(0.01));
		assertThat(ladybug.y() + ladybug.radius()).isCloseTo(letter.pressedBy(1).getBounds2D().getMinY(), within(0.1));
		assertThat(ladybug.flattening()).isCloseTo(1, within(0.01));
	}

	@Test
	@DisplayName("Entre deux lettres, elle est en l'air, tournée vers la gauche, et n'enfonce rien")
	void sheJumpsBetweenLetters() {
		assertThat(LadybugRun.pressAt(4480)).isEmpty();
		assertThat(at(4480).y()).isLessThan(at(4180).y() - 50);
		assertThat(at(4480).heading()).isEqualTo(GameMainConstants.POINT_LEFT);
	}

	@Test
	@DisplayName("À la fin, bouche fermée, elle est le point du « i »")
	void sheEndsAsTheDotOfTheI() {
		var dot = at(STILL_ON_THE_I);
		var stem = LogoLetter.I.pressedBy(0).getBounds2D();

		assertThat(dot.x()).isCloseTo(stem.getCenterX(), within(0.1));
		assertThat(dot.y() + dot.radius()).isCloseTo(stem.getMinY(), within(0.1));
		assertThat(dot.mouthFrame()).isZero();
		assertThat(dot.flattening()).isZero();
		assertThat(LongStream.range(0, 240).map(offset -> at(5900 + offset).mouthFrame()).distinct().count())
		        .as("juste avant, elle croque encore").isEqualTo(4);
	}
}
