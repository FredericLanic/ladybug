package com.kycox.game.engine.maze;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.kycox.game.constant.game.GameMainConstants;
import com.kycox.game.tools.Position;
import com.kycox.game.tools.Utils;

/** La porte s'ouvre à vol d'oiseau, en pixels, et clignote un peu avant (étape 7 bis.1). */
class ProximityTriggerTest {
	private static final int SIZE = GameMainConstants.BLOCK_SIZE;
	private static final Position DOOR = new Position(5, 5);
	private final Position doorPixels = Utils.convertBlockPointToGraphicPoint(DOOR);

	/** Un personnage à {@code dx}, {@code dy} pixels de la porte. */
	private Position bearerAt(int dx, int dy) {
		return new Position(doorPixels.x() + dx, doorPixels.y() + dy);
	}

	@Test
	@DisplayName("Sans personnage à pouvoir, la porte ne s'ouvre pas et ne clignote pas")
	void nobodyMeansNothing() {
		var trigger = new ProximityTrigger(1.75);

		assertThat(trigger.wantsOpen(DOOR, List.of())).isFalse();
		assertThat(trigger.isApproached(DOOR, List.of())).isFalse();
	}

	@Test
	@DisplayName("Un personnage sur la porte l'ouvre")
	void bearerOnTheDoorOpensIt() {
		assertThat(new ProximityTrigger(1.75).wantsOpen(DOOR, List.of(bearerAt(0, 0)))).isTrue();
	}

	@ParameterizedTest(name = "à {0} pixels sur l'axe x : ouverte = {1}")
	@CsvSource({ "0,true", "40,true", "83,true", "84,true", "85,false", "120,false", "-83,true", "-85,false" })
	@DisplayName("Le rayon d'ouverture est de 1,75 case, bord compris")
	void openingRadiusIsOneAndThreeQuarterCells(int dx, boolean expected) {
		assertThat(SIZE * 1.75).isEqualTo(84.0); // les valeurs ci-dessus supposent des cases de 48 pixels
		assertThat(new ProximityTrigger(1.75).wantsOpen(DOOR, List.of(bearerAt(dx, 0)))).isEqualTo(expected);
	}

	@Test
	@DisplayName("La distance est à vol d'oiseau : la diagonale compte en pixels, pas en cases")
	void distanceIsMeasuredAsTheCrowFlies() {
		var trigger = new ProximityTrigger(1.0);
		var diagonalInside = bearerAt(33, 33); // ≈ 46,7 px
		var diagonalOutside = bearerAt(35, 35); // ≈ 49,5 px

		assertThat(trigger.wantsOpen(DOOR, List.of(diagonalInside))).isTrue();
		assertThat(trigger.wantsOpen(DOOR, List.of(diagonalOutside))).isFalse();
	}

	@Test
	@DisplayName("Un seul personnage proche suffit, même si les autres sont loin")
	void oneNearBearerIsEnough() {
		var trigger = new ProximityTrigger(1.75);

		assertThat(trigger.wantsOpen(DOOR, List.of(bearerAt(500, 500), bearerAt(10, 10), bearerAt(-400, 0)))).isTrue();
		assertThat(trigger.wantsOpen(DOOR, List.of(bearerAt(500, 500), bearerAt(-400, 0)))).isFalse();
	}

	@Test
	@DisplayName("Le mouvement est sans à-coup : un pixel de plus ou de moins change le résultat")
	void openingFollowsThePixel() {
		var trigger = new ProximityTrigger(1.75);

		assertThat(trigger.wantsOpen(DOOR, List.of(bearerAt(84, 0)))).isTrue();
		assertThat(trigger.wantsOpen(DOOR, List.of(bearerAt(85, 0)))).isFalse();
	}

	@Test
	@DisplayName("Les murs ne comptent pas : l'ouverture ne dépend que de la position du personnage")
	void wallsDoNotMatter() {
		var trigger = new ProximityTrigger(1.75);
		var behindAWall = bearerAt(0, SIZE + 10); // couloir voisin, un mur plus loin

		assertThat(trigger.wantsOpen(DOOR, Set.of(behindAWall))).isTrue();
	}

	@Test
	@DisplayName("Le clignotement commence plus loin que l'ouverture (2,5 cases par défaut)")
	void approachStartsFartherThanOpening() {
		var trigger = new ProximityTrigger(1.75);
		var between = bearerAt(100, 0); // plus loin que 84 px, moins que 120 px

		assertThat(trigger.wantsOpen(DOOR, List.of(between))).isFalse();
		assertThat(trigger.isApproached(DOOR, List.of(between))).isTrue();
		assertThat(trigger.isApproached(DOOR, List.of(bearerAt(121, 0)))).isFalse();
	}

	@Test
	@DisplayName("Un personnage qui ouvre la porte la fait aussi clignoter")
	void whoOpensAlsoApproaches() {
		var trigger = new ProximityTrigger(1.75);

		assertThat(trigger.isApproached(DOOR, List.of(bearerAt(0, 0)))).isTrue();
	}

	@Test
	@DisplayName("Le rayon d'approche n'est jamais sous le rayon d'ouverture")
	void approachRadiusIsNeverBelowTheOpeningRadius() {
		var trigger = new ProximityTrigger(2.0, 1.0);
		var justInside = bearerAt(90, 0); // dans les 2 cases d'ouverture

		assertThat(trigger.wantsOpen(DOOR, List.of(justInside))).isTrue();
		assertThat(trigger.isApproached(DOOR, List.of(justInside))).isTrue();
	}

	@ParameterizedTest(name = "rayon {0} refusé")
	@CsvSource({ "0", "-1", "-0.5" })
	@DisplayName("Un rayon nul ou négatif est refusé")
	void nonPositiveRadiusIsRejected(double radius) {
		assertThatThrownBy(() -> new ProximityTrigger(radius)).isInstanceOf(IllegalArgumentException.class);
	}

	@Test
	@DisplayName("Un déclencheur sans réponse sur l'approche ne fait jamais clignoter (défaut de DoorTrigger)")
	void defaultTriggerNeverApproaches() {
		DoorTrigger always = (door, bearers) -> true;

		assertThat(always.wantsOpen(DOOR, List.of())).isTrue();
		assertThat(always.isApproached(DOOR, List.of(bearerAt(0, 0)))).isFalse();
	}
}
