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
import com.kycox.game.constant.game.GameMainConstants;
import com.kycox.game.constant.ghost.GhostStatus;
import com.kycox.game.tools.Position;
import com.kycox.game.tools.maths.BlinkySpeedIndex;
import com.kycox.game.tools.maths.SpeedFunction;

/**
 * Tests de la vitesse des fantômes (étape 6.0), écrits <b>avant</b> de déplacer
 * le code dans une politique de vitesse : jusqu'ici, seul le « golden master »
 * la verrouillait, sur trois parties.
 * <p>
 * Règles vérifiées : vitesse de départ (Blinky, Pinky, Inky : un cran de moins
 * que la base du niveau ; Clyde : la base), fantôme effrayé (départ − 1), rage de
 * Blinky (ordinateur, pas effrayé), et règle 1 : au début de chaque niveau,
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

	private Ghost blinky(int numLevel) {
		var blinky = Ghosts.named("Blinky");
		var rage = new RageSpeed(new StandardSpeed(StandardSpeed.Mode.MINUS), new BlinkySpeedIndex(),
		        speedFunction(LADYBUG_LOW_LIMIT));
		blinky.setSpeedPolicy(rage);
		withSpeed(blinky);
		blinky.setInitSpeed(numLevel);
		return blinky;
	}

	/** Même réglage que le XML : Clyde à la base du niveau, les autres un cran dessous. */
	private Ghost standard(Ghost ghost, int numLevel) {
		var mode = "Clyde".equals(ghost.getName()) ? StandardSpeed.Mode.NORMAL : StandardSpeed.Mode.MINUS;
		ghost.setSpeedPolicy(new StandardSpeed(mode));
		withSpeed(ghost);
		ghost.setInitSpeed(numLevel);
		return ghost;
	}

	@ParameterizedTest(name = "niveau {0}")
	@CsvSource({ "1", "5", "15", "30" })
	@DisplayName("Départ : Blinky, Pinky et Inky un cran sous la base, Clyde à la base")
	void startSpeedFollowsTheLevel(int numLevel) {
		var base = ghostSpeedFunction.getRealIndexSpeed(numLevel);

		assertThat(blinky(numLevel).getStartSpeedIndex()).isEqualTo(base - 1);
		assertThat(standard(Ghosts.named("Pinky"), numLevel).getStartSpeedIndex()).isEqualTo(base - 1);
		assertThat(standard(Ghosts.named("Inky"), numLevel).getStartSpeedIndex()).isEqualTo(base - 1);
		assertThat(standard(Ghosts.named("Clyde"), numLevel).getStartSpeedIndex()).isEqualTo(base);
	}

	@Test
	@DisplayName("Au niveau 1, la base des fantômes est l'indice 2 : départ 1 (MINUS) ou 2 (Clyde)")
	void levelOneAbsoluteValues() {
		assertThat(standard(Ghosts.named("Pinky"), 1).getStartSpeedIndex()).isEqualTo(1);
		assertThat(standard(Ghosts.named("Clyde"), 1).getStartSpeedIndex()).isEqualTo(2);
	}

	static Stream<Ghost> standardGhosts() {
		return Stream.of(Ghosts.named("Pinky"), Ghosts.named("Inky"), Ghosts.named("Clyde"));
	}

	@ParameterizedTest
	@MethodSource("standardGhosts")
	@DisplayName("Pinky, Inky, Clyde : normal ou joué par un humain, la vitesse reste celle du départ")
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
	@DisplayName("Pinky, Inky, Clyde : effrayé, un cran de moins que le départ")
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
	@DisplayName("Blinky effrayé : un cran de moins que le départ, sans rage")
	void blinkyScaredHasNoRage() {
		var blinky = blinky(10);
		blinky.setStatus(GhostStatus.SCARED);

		blinky.setSpeed(10, 100);

		assertThat(blinky.getSpeedIndex()).isEqualTo(blinky.getStartSpeedIndex() - 1);
	}

	@Test
	@DisplayName("Blinky joué par un humain : pas de rage")
	void blinkyHumanHasNoRage() {
		var blinky = blinky(10);
		blinky.setComputed(false);

		blinky.setSpeed(10, 100);

		assertThat(blinky.getSpeedIndex()).isEqualTo(blinky.getStartSpeedIndex());
	}

	@ParameterizedTest(name = "{0} % mangé -> départ + {1}")
	@CsvSource({ "0, 0", "79, 0", "80, 1", "99, 2", "100, 3" })
	@DisplayName("Blinky à l'ordinateur, niveau 1 : la rage ajoute +1 à 80 % et +3 à 100 %")
	void blinkyRageFollowsEatenPercentage(int perCent, int expectedBonus) {
		var blinky = blinky(1);
		blinky.setStatus(GhostStatus.NORMAL);

		blinky.setSpeed(1, perCent);

		assertThat(blinky.getSpeedIndex()).isEqualTo(blinky.getStartSpeedIndex() + expectedBonus);
	}

	@Test
	@DisplayName("Au dernier niveau, la rage est à fond dès 65 % mangé, et plafonnée à la vitesse de Ladybug")
	void blinkyRageIsEarlierAndCappedByLadybugAtTheLastLevel() {
		var blinky = blinky(GameMainConstants.NBR_LEVELS);
		blinky.setStatus(GhostStatus.NORMAL);
		var ladybugIndex = speedFunction(LADYBUG_LOW_LIMIT).getRealIndexSpeed(GameMainConstants.NBR_LEVELS);

		blinky.setSpeed(GameMainConstants.NBR_LEVELS, 40);
		assertThat(blinky.getSpeedIndex()).isEqualTo(blinky.getStartSpeedIndex());

		blinky.setSpeed(GameMainConstants.NBR_LEVELS, 65);
		assertThat(blinky.getSpeedIndex()).isEqualTo(ladybugIndex);

		blinky.setSpeed(GameMainConstants.NBR_LEVELS, 100);
		assertThat(blinky.getSpeedIndex()).isEqualTo(ladybugIndex);
	}

	@ParameterizedTest(name = "niveau {0}")
	@ValueSource(ints = { 1, 5, 10, 20, 25, 30 })
	@DisplayName("Règle 3 : la rage de Blinky ne dépasse jamais la vitesse de base de Ladybug")
	void blinkyNeverOutrunsLadybug(int numLevel) {
		var blinky = blinky(numLevel);
		blinky.setStatus(GhostStatus.NORMAL);
		var ladybugIndex = speedFunction(LADYBUG_LOW_LIMIT).getRealIndexSpeed(numLevel);

		blinky.setSpeed(numLevel, 100);

		assertThat(blinky.getSpeedIndex()).isLessThanOrEqualTo(ladybugIndex);
	}

	@Test
	@DisplayName("Fantôme mangé : un cran de plus que la base du niveau")
	void eatenGhostRunsHomeFaster() {
		var pinky = standard(Ghosts.named("Pinky"), 10);

		pinky.setSettingAfterBeEaten(10);

		assertThat(pinky.getStatus()).isEqualTo(GhostStatus.DYING);
		assertThat(pinky.getSpeedIndex()).isEqualTo(ghostSpeedFunction.getRealIndexSpeedPlus(10));
	}

	@ParameterizedTest(name = "niveau {0}")
	@ValueSource(ints = { 1, 2, 3, 5, 10, 15, 18, 19, 20, 25, 29, 30 })
	@DisplayName("Règle 1 : au début du niveau, aucun fantôme n'est plus rapide que Ladybug (l'égalité est permise)")
	// Décision du 28/11/2026 : un fantôme peut avoir la même vitesse que Ladybug
	// (c'est le cas de Clyde dès le niveau 19), jamais plus.
	void ladybugIsFasterThanGhostsAtLevelStart(int numLevel) {
		var ladybug = new Ladybug();
		ladybug.setSpeedFunction(speedFunction(LADYBUG_LOW_LIMIT));
		ladybug.setSpeedIndex(ladybug.getSpeedFunction().getRealIndexSpeed(numLevel));

		assertThat(ladybug.getSpeed()).isGreaterThanOrEqualTo(speedAtStart(blinky(numLevel)));
		assertThat(ladybug.getSpeed()).isGreaterThanOrEqualTo(speedAtStart(standard(Ghosts.named("Pinky"), numLevel)));
		assertThat(ladybug.getSpeed()).isGreaterThanOrEqualTo(speedAtStart(standard(Ghosts.named("Inky"), numLevel)));
		assertThat(ladybug.getSpeed()).isGreaterThanOrEqualTo(speedAtStart(standard(Ghosts.named("Clyde"), numLevel)));
	}

	private static int speedAtStart(Ghost ghost) {
		return GameMainConstants.VALID_SPEEDS
		        .get(Math.min(ghost.getStartSpeedIndex(), GameMainConstants.VALID_SPEEDS.size() - 1));
	}
}
