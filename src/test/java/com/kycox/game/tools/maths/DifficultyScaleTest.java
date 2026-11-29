package com.kycox.game.tools.maths;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.constant.game.GameMainConstants;

/**
 * Tests de {@link DifficultyScale} (idée I24) : l'échelle réglable remplace la
 * constante des 30 niveaux dans les courbes de difficulté.
 */
class DifficultyScaleTest {

	@Test
	@DisplayName("L'échelle par défaut reprend les 30 niveaux historiques")
	void defaultScaleKeepsThirtyLevels() {
		assertThat(DifficultyScale.DEFAULT.maxDifficultyLevel()).isEqualTo(GameMainConstants.NBR_LEVELS);
	}

	@Test
	@DisplayName("Une échelle de moins de 2 niveaux est refusée (division par zéro dans les courbes)")
	void tooSmallScaleIsRejected() {
		assertThatThrownBy(() -> new DifficultyScale(1)).isInstanceOf(IllegalArgumentException.class);
	}

	@Test
	@DisplayName("La vitesse atteint son maximum au dernier niveau de l'échelle réglée")
	void speedFunctionFollowsTheScale() {
		var shortScale = new SpeedFunction();
		shortScale.setLowLimit(2);
		shortScale.setDifficultyScale(new DifficultyScale(10));
		shortScale.init();

		var defaultScale = new SpeedFunction();
		defaultScale.setLowLimit(2);
		defaultScale.init();

		assertThat(shortScale.getRealIndexSpeed(10)).isEqualTo(GameMainConstants.VALID_SPEEDS.size() - 1);
		assertThat(shortScale.getRealIndexSpeed(10)).isGreaterThan(defaultScale.getRealIndexSpeed(10));
	}

	@Test
	@DisplayName("Au-delà du plafond, la difficulté ne monte plus")
	void difficultyStopsRisingAboveTheCeiling() {
		var scale = new DifficultyScale(10);
		var function = new SpeedFunction();
		function.setLowLimit(2);
		function.setDifficultyScale(scale);
		function.init();

		assertThat(function.getRealIndexSpeed(50)).isEqualTo(function.getRealIndexSpeed(10));
		assertThat(scale.capped(50)).isEqualTo(10);
		assertThat(scale.capped(4)).isEqualTo(4);
	}

	@Test
	@DisplayName("La sensibilité des fantômes suit l'échelle : 70 % au dernier niveau")
	void sensitivityFollowsTheScale() {
		var behaviour = new GhostSensitiveBehaviour();
		behaviour.setDifficultyScale(new DifficultyScale(10));
		behaviour.setNumLevel(10);

		var active = 0;
		for (var i = 0; i < 10_000; i++) {
			if (behaviour.isActive()) {
				active++;
			}
		}
		assertThat(active / 10_000.0).isBetween(0.64, 0.74);
	}
}
