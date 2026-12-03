package com.kycox.game.constant.level.file;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.kycox.game.tools.Position;

/** Une zone cachée est un rectangle de cases, coins compris (chemins cachés). */
class HiddenZoneTest {

	@Test
	@DisplayName("Les coins donnés dans le désordre sont rangés : from en haut à gauche, to en bas à droite")
	void cornersAreSorted() {
		var zone = new HiddenZone(new Position(7, 5), new Position(3, 3));

		assertThat(zone.from()).isEqualTo(new Position(3, 3));
		assertThat(zone.to()).isEqualTo(new Position(7, 5));
	}

	@Test
	@DisplayName("Deux coins sur des diagonales opposées autrement : x et y sont rangés séparément")
	void mixedCornersAreSortedPerAxis() {
		var zone = new HiddenZone(new Position(7, 3), new Position(3, 5));

		assertThat(zone.from()).isEqualTo(new Position(3, 3));
		assertThat(zone.to()).isEqualTo(new Position(7, 5));
	}

	@Test
	@DisplayName("Une zone d'une seule case contient cette case")
	void singleCellZone() {
		var zone = new HiddenZone(new Position(4, 4), new Position(4, 4));

		assertThat(zone.cells()).containsExactly(new Position(4, 4));
		assertThat(zone.contains(new Position(4, 4))).isTrue();
	}

	@Test
	@DisplayName("Un couloir horizontal liste ses cases de gauche à droite, coins compris")
	void horizontalCorridorCells() {
		var zone = new HiddenZone(new Position(3, 3), new Position(7, 3));

		assertThat(zone.cells()).containsExactly(new Position(3, 3), new Position(4, 3), new Position(5, 3),
		        new Position(6, 3), new Position(7, 3));
	}

	@Test
	@DisplayName("Un couloir vertical liste ses cases de haut en bas")
	void verticalCorridorCells() {
		var zone = new HiddenZone(new Position(2, 5), new Position(2, 2));

		assertThat(zone.cells()).containsExactly(new Position(2, 2), new Position(2, 3), new Position(2, 4),
		        new Position(2, 5));
	}

	@Test
	@DisplayName("Un rectangle liste ses cases ligne par ligne")
	void rectangleCellsAreRowByRow() {
		var zone = new HiddenZone(new Position(1, 1), new Position(2, 2));

		assertThat(zone.cells()).isEqualTo(List.of(new Position(1, 1), new Position(2, 1), new Position(1, 2),
		        new Position(2, 2)));
	}

	@Test
	@DisplayName("Le nombre de cases est largeur × hauteur")
	void cellCountIsWidthTimesHeight() {
		assertThat(new HiddenZone(new Position(0, 0), new Position(4, 2)).cells()).hasSize(15);
	}

	@ParameterizedTest(name = "case ({0},{1}) dans la zone (3,3)-(7,3) : {2}")
	@CsvSource({ "3,3,true", "5,3,true", "7,3,true", "2,3,false", "8,3,false", "5,2,false", "5,4,false", "0,0,false" })
	@DisplayName("contains : bords compris, une case voisine hors de la zone ne l'est pas")
	void containsIncludesTheEdgesOnly(int x, int y, boolean expected) {
		var zone = new HiddenZone(new Position(3, 3), new Position(7, 3));

		assertThat(zone.contains(new Position(x, y))).isEqualTo(expected);
	}

	@Test
	@DisplayName("contains et cells sont d'accord : chaque case listée est contenue")
	void containsAgreesWithCells() {
		var zone = new HiddenZone(new Position(2, 2), new Position(5, 4));

		for (var cell : zone.cells()) {
			assertThat(zone.contains(cell)).as(cell.toString()).isTrue();
		}
	}

	@Test
	@DisplayName("Deux zones avec les mêmes coins, dans n'importe quel ordre, sont égales")
	void zonesWithTheSameCornersAreEqual() {
		assertThat(new HiddenZone(new Position(7, 3), new Position(3, 3)))
		        .isEqualTo(new HiddenZone(new Position(3, 3), new Position(7, 3)));
	}
}
