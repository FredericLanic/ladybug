package com.kycox.game.tools.maths;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Tests de {@link BlinkySpeedIndex} : bonus de vitesse de Blinky selon le
 * pourcentage de gommes mangées. La parabole passe par (0, 0), (80, 1) et
 * (100, 3).
 */
class BlinkySpeedIndexTest {
	private BlinkySpeedIndex blinkySpeedIndex;

	@BeforeEach
	void setUp() {
		blinkySpeedIndex = new BlinkySpeedIndex();
	}

	@ParameterizedTest(name = "niveau {0} -> rage à fond dès {1} % mangé")
	@CsvSource({ "1, 100", "16, 82", "30, 65" })
	@DisplayName("La rage arrive plus tôt avec le niveau : seuil de 100 % (niveau 1) à 65 % (niveau 30)")
	void rageArrivesEarlierWithTheLevel(int numLevel, int thresholdPerCent) {
		assertThat(blinkySpeedIndex.getIncrementSpeedIndex(numLevel, thresholdPerCent)).isEqualTo(3);
		assertThat(blinkySpeedIndex.getIncrementSpeedIndex(numLevel, thresholdPerCent - 10)).isLessThan(3);
	}

	@Test
	@DisplayName("Au-delà du seuil, plateau : la rage ne monte plus")
	void plateauAboveTheThreshold() {
		assertThat(blinkySpeedIndex.getIncrementSpeedIndex(30, 100)).isEqualTo(3);
	}

	@Test
	@DisplayName("Au-delà du plafond de difficulté, le seuil ne baisse plus")
	void thresholdStopsFallingAboveTheCeiling() {
		assertThat(blinkySpeedIndex.getIncrementSpeedIndex(60, 70)).isEqualTo(blinkySpeedIndex.getIncrementSpeedIndex(30, 70));
	}

	@ParameterizedTest(name = "{0} % mangé -> +{1}")
	@CsvSource({ "0, 0", "50, 0", "79, 0", "80, 1", "81, 1", "99, 2", "100, 3" })
	@DisplayName("Blinky accélère à la fin du labyrinthe : +1 à 80 %, +3 à 100 %")
	void bonusFollowsTheCurve(int perCent, int expectedBonus) {
		assertThat(blinkySpeedIndex.getIncrementSpeedIndex(1, perCent)).isEqualTo(expectedBonus);
	}
}
