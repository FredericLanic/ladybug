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
package com.kycox.game.body.ghost;

import com.kycox.game.testutil.Ghosts;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.kycox.game.body.ladybug.Ladybug;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.constant.ghost.GhostStatus;
import com.kycox.game.tools.Position;
import com.kycox.game.tools.maths.RageSpeedIndex;
import com.kycox.game.tools.maths.SpeedFunction;

/**
 * Tests de la vitesse des fantômes (étape 6.0), écrits <b>avant</b> de déplacer
 * le code dans une politique de vitesse : jusqu'ici, seul le « golden master »
 * la verrouillait, sur trois parties.
 * <p>
 * Règles vérifiées : vitesse de départ (Krok, Fizz, Blub : un cran de moins
 * que la base du niveau ; Zorg : la base), fantôme effrayé (départ − 1), rage de
 * Krok (ordinateur, pas effrayé), et règle 1 : au début de chaque niveau,
 * Ladybug n'est jamais moins rapide qu'un fantôme.
 */
class GhostSpeedTest {
	/** Même réglage que {@code application-context.xml}. */
	private static final int GHOST_LOW_LIMIT = 2;
	private static final int LADYBUG_LOW_LIMIT = 4;

	private SpeedFunction ghostSpeedFunction;

	private static SpeedFunction speedFunction(int lowLimit) {
		var function = new SpeedFunction();
		function.setLowLimit(lowLimit);
		function.init();
		return function;
	}

	@BeforeEach
	void setUp() {
		ghostSpeedFunction = speedFunction(GHOST_LOW_LIMIT);
	}

	private Ghost withSpeed(Ghost ghost) {
		ghost.setSpeedFunction(ghostSpeedFunction);
		// sur une case exacte : la vitesse ne change qu'à cet endroit
		ghost.setPosition(new Position(0, 0));
		return ghost;
	}

	private Ghost krok(int numLevel) {
		var krok = Ghosts.named("Krok");
		var rage = new RageSpeed(new StandardSpeed(StandardSpeed.Mode.MINUS), new RageSpeedIndex(),
		        speedFunction(LADYBUG_LOW_LIMIT));
		krok.setSpeedPolicy(rage);
		withSpeed(krok);
		krok.setInitSpeed(numLevel);
		return krok;
	}

	/** Même réglage que le XML : Zorg à la base du niveau, les autres un cran dessous. */
	private Ghost standard(Ghost ghost, int numLevel) {
		var mode = "Zorg".equals(ghost.getName()) ? StandardSpeed.Mode.NORMAL : StandardSpeed.Mode.MINUS;
		ghost.setSpeedPolicy(new StandardSpeed(mode));
		withSpeed(ghost);
		ghost.setInitSpeed(numLevel);
		return ghost;
	}

	@ParameterizedTest(name = "niveau {0}")
	@CsvSource({ "1", "5", "15", "30" })
	@DisplayName("Départ : Krok, Fizz et Blub un cran sous la base, Zorg à la base")
	void startSpeedFollowsTheLevel(int numLevel) {
		var base = ghostSpeedFunction.getRealIndexSpeed(numLevel);

		assertThat(krok(numLevel).getStartSpeedIndex()).isEqualTo(base - 1);
		assertThat(standard(Ghosts.named("Fizz"), numLevel).getStartSpeedIndex()).isEqualTo(base - 1);
		assertThat(standard(Ghosts.named("Blub"), numLevel).getStartSpeedIndex()).isEqualTo(base - 1);
		assertThat(standard(Ghosts.named("Zorg"), numLevel).getStartSpeedIndex()).isEqualTo(base);
	}

	@Test
	@DisplayName("Au niveau 1, la base des fantômes est l'indice 2 : départ 1 (MINUS) ou 2 (Zorg)")
	void levelOneAbsoluteValues() {
		assertThat(standard(Ghosts.named("Fizz"), 1).getStartSpeedIndex()).isEqualTo(1);
		assertThat(standard(Ghosts.named("Zorg"), 1).getStartSpeedIndex()).isEqualTo(2);
	}

	static Stream<Ghost> standardGhosts() {
		return Stream.of(Ghosts.named("Fizz"), Ghosts.named("Blub"), Ghosts.named("Zorg"));
	}

	@ParameterizedTest
	@MethodSource("standardGhosts")
	@DisplayName("Fizz, Blub, Zorg : normal ou joué par un humain, la vitesse reste celle du départ")
	void standardGhostKeepsStartSpeed(Ghost ghost) {
		standard(ghost, 10);
		var start = ghost.getStartSpeedIndex();

		ghost.setStatus(GhostStatus.NORMAL);
		ghost.setComputed(true);
		ghost.setSpeed(10, 100);
		assertThat(ghost.getSpeedIndex()).isEqualTo(start);

		ghost.setComputed(false);
		ghost.setSpeed(10, 100);
		assertThat(ghost.getSpeedIndex()).isEqualTo(start);
	}

	@ParameterizedTest
	@MethodSource("standardGhosts")
	@DisplayName("Fizz, Blub, Zorg : effrayé, un cran de moins que le départ")
	void standardGhostIsSlowerWhenScared(Ghost ghost) {
		standard(ghost, 10);
		ghost.setStatus(GhostStatus.SCARED);

		ghost.setSpeed(10, 0);

		assertThat(ghost.getSpeedIndex()).isEqualTo(ghost.getStartSpeedIndex() - 1);
	}

	@ParameterizedTest
	@MethodSource("standardGhosts")
	@DisplayName("La vitesse ne change qu'une fois le fantôme exactement sur une case")
	void speedChangesOnlyOnABlock(Ghost ghost) {
		standard(ghost, 10);
		ghost.setStatus(GhostStatus.SCARED);
		ghost.setPosition(new Position(1, 0));
		var before = ghost.getSpeedIndex();

		ghost.setSpeed(10, 0);

		assertThat(ghost.getSpeedIndex()).isEqualTo(before);
	}

	@Test
	@DisplayName("Krok effrayé : un cran de moins que le départ, sans rage")
	void krokScaredHasNoRage() {
		var krok = krok(10);
		krok.setStatus(GhostStatus.SCARED);

		krok.setSpeed(10, 100);

		assertThat(krok.getSpeedIndex()).isEqualTo(krok.getStartSpeedIndex() - 1);
	}

	@Test
	@DisplayName("Krok joué par un humain : pas de rage")
	void krokHumanHasNoRage() {
		var krok = krok(10);
		krok.setComputed(false);

		krok.setSpeed(10, 100);

		assertThat(krok.getSpeedIndex()).isEqualTo(krok.getStartSpeedIndex());
	}

	@ParameterizedTest(name = "{0} % mangé -> départ + {1}")
	@CsvSource({ "0, 0", "79, 0", "80, 1", "99, 2", "100, 3" })
	@DisplayName("Krok à l'ordinateur, niveau 1 : la rage ajoute +1 à 80 % et +3 à 100 %")
	void krokRageFollowsEatenPercentage(int perCent, int expectedBonus) {
		var krok = krok(1);
		krok.setStatus(GhostStatus.NORMAL);

		krok.setSpeed(1, perCent);

		assertThat(krok.getSpeedIndex()).isEqualTo(krok.getStartSpeedIndex() + expectedBonus);
	}

	@Test
	@DisplayName("Au dernier niveau, la rage est à fond dès 65 % mangé, et plafonnée à la vitesse de Ladybug")
	void krokRageIsEarlierAndCappedByLadybugAtTheLastLevel() {
		var krok = krok(GameMainConstants.NBR_LEVELS);
		krok.setStatus(GhostStatus.NORMAL);
		var ladybugIndex = speedFunction(LADYBUG_LOW_LIMIT).getRealIndexSpeed(GameMainConstants.NBR_LEVELS);

		krok.setSpeed(GameMainConstants.NBR_LEVELS, 40);
		assertThat(krok.getSpeedIndex()).isEqualTo(krok.getStartSpeedIndex());

		krok.setSpeed(GameMainConstants.NBR_LEVELS, 65);
		assertThat(krok.getSpeedIndex()).isEqualTo(ladybugIndex);

		krok.setSpeed(GameMainConstants.NBR_LEVELS, 100);
		assertThat(krok.getSpeedIndex()).isEqualTo(ladybugIndex);
	}

	@ParameterizedTest(name = "niveau {0}")
	@ValueSource(ints = { 1, 5, 10, 20, 25, 30 })
	@DisplayName("Règle 3 : la rage de Krok ne dépasse jamais la vitesse de base de Ladybug")
	void krokNeverOutrunsLadybug(int numLevel) {
		var krok = krok(numLevel);
		krok.setStatus(GhostStatus.NORMAL);
		var ladybugIndex = speedFunction(LADYBUG_LOW_LIMIT).getRealIndexSpeed(numLevel);

		krok.setSpeed(numLevel, 100);

		assertThat(krok.getSpeedIndex()).isLessThanOrEqualTo(ladybugIndex);
	}

	@Test
	@DisplayName("Fantôme mangé : un cran de plus que la base du niveau")
	void eatenGhostRunsHomeFaster() {
		var fizz = standard(Ghosts.named("Fizz"), 10);

		fizz.setSettingAfterBeEaten(10);

		assertThat(fizz.getStatus()).isEqualTo(GhostStatus.DYING);
		assertThat(fizz.getSpeedIndex()).isEqualTo(ghostSpeedFunction.getRealIndexSpeedPlus(10));
	}

	@ParameterizedTest(name = "niveau {0}")
	@ValueSource(ints = { 1, 2, 3, 5, 10, 15, 18, 19, 20, 25, 29, 30 })
	@DisplayName("Règle 1 : au début du niveau, aucun fantôme n'est plus rapide que Ladybug (l'égalité est permise)")
	// Décision du 28/11/2026 : un fantôme peut avoir la même vitesse que Ladybug
	// (c'est le cas de Zorg dès le niveau 19), jamais plus.
	void ladybugIsFasterThanGhostsAtLevelStart(int numLevel) {
		var ladybug = new Ladybug();
		ladybug.setSpeedFunction(speedFunction(LADYBUG_LOW_LIMIT));
		ladybug.setSpeedIndex(ladybug.getSpeedFunction().getRealIndexSpeed(numLevel));

		assertThat(ladybug.getSpeed()).isGreaterThanOrEqualTo(speedAtStart(krok(numLevel)));
		assertThat(ladybug.getSpeed()).isGreaterThanOrEqualTo(speedAtStart(standard(Ghosts.named("Fizz"), numLevel)));
		assertThat(ladybug.getSpeed()).isGreaterThanOrEqualTo(speedAtStart(standard(Ghosts.named("Blub"), numLevel)));
		assertThat(ladybug.getSpeed()).isGreaterThanOrEqualTo(speedAtStart(standard(Ghosts.named("Zorg"), numLevel)));
	}

	private static int speedAtStart(Ghost ghost) {
		return GameMainConstants.VALID_SPEEDS
		        .get(Math.min(ghost.getStartSpeedIndex(), GameMainConstants.VALID_SPEEDS.size() - 1));
	}
}
