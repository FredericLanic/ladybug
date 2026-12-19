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
package com.kycox.game.maze;

import static org.assertj.core.api.Assertions.assertThat;

import com.kycox.game.tools.GameMainConstants;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.List;

/**
 * Tests de {@link ScreenBlock} : une case du labyrinthe, ses bordures et ses
 * indicateurs.
 * <p>
 * Les bordures sont décrites par un ensemble de {@link Border} ; un test les
 * pose explicitement, ce qui rend chaque cas lisible (« une case fermée à
 * gauche et à droite »).
 */
class ScreenBlockTest {

	private static ScreenBlock withBorders(Border... borders) {
		var set = EnumSet.noneOf(Border.class);
		set.addAll(List.of(borders));
		return new ScreenBlock(0, set);
	}

	@Test
	@DisplayName("clone : une copie indépendante, ses bordures ne bougent pas avec celles de l'original")
	void cloneIsAnIndependentCopy() {
		var original = withBorders(Border.UP);
		original.setContent(16);

		var copy = original.clone();
		copy.addBorderDown();

		assertThat(copy).isNotNull().isNotSameAs(original);
		assertThat(copy.getContent()).isEqualTo(16);
		assertThat(copy.isBorderUp()).isTrue();
		assertThat(copy.isBorderDown()).isTrue();
		assertThat(original.isBorderDown()).isFalse();
	}

	@Test
	@DisplayName("Sortie d'une case sans aucune bordure : la gauche est cherchée en premier")
	void exitWithoutBordersIsLeft() {
		assertThat(withBorders().getDirectionInDeadEnd()).isEqualTo(GameMainConstants.POINT_LEFT);
	}

	@Test
	@DisplayName("Fermée à gauche : on sort par la droite")
	void exitWhenLeftIsClosedIsRight() {
		assertThat(withBorders(Border.LEFT).getDirectionInDeadEnd()).isEqualTo(GameMainConstants.POINT_RIGHT);
	}

	@Test
	@DisplayName("Fermée à gauche et à droite : on sort par le haut")
	void exitWhenLeftAndRightAreClosedIsUp() {
		assertThat(withBorders(Border.LEFT, Border.RIGHT).getDirectionInDeadEnd())
		        .isEqualTo(GameMainConstants.POINT_UP);
	}

	@Test
	@DisplayName("Seul le bas est ouvert : on sort par le bas")
	void exitWhenOnlyDownIsOpenIsDown() {
		assertThat(withBorders(Border.LEFT, Border.RIGHT, Border.UP).getDirectionInDeadEnd())
		        .isEqualTo(GameMainConstants.POINT_DOWN);
	}

	@Test
	@DisplayName("Fermée des quatre côtés : aucune sortie, et la case est bloquée")
	void fullyClosedHasNoExitAndIsBlocked() {
		var closed = withBorders(Border.values());

		assertThat(closed.getDirectionInDeadEnd()).isEqualTo(GameMainConstants.POINT_ZERO);
		assertThat(closed.isBlocked()).isTrue();
	}

	@Test
	@DisplayName("Une case qui a une sortie n'est pas bloquée")
	void aBlockWithAnExitIsNotBlocked() {
		assertThat(withBorders(Border.LEFT, Border.RIGHT, Border.UP).isBlocked()).isFalse();
	}

	@Test
	@DisplayName("Une impasse a exactement trois bordures : ni deux, ni quatre")
	void aDeadEndHasExactlyThreeBorders() {
		assertThat(withBorders(Border.LEFT, Border.RIGHT).isDeadEnd()).isFalse();
		assertThat(withBorders(Border.LEFT, Border.RIGHT, Border.UP).isDeadEnd()).isTrue();
		assertThat(withBorders(Border.values()).isDeadEnd()).isFalse();
	}

	@Test
	@DisplayName("Le point de régénération des fantômes n'existe qu'une fois ajouté, et ne se confond pas avec une méga-gomme")
	void ghostReviverIsOnlyThereOnceAdded() {
		var block = withBorders();
		assertThat(block.isGhostReviver()).isFalse();

		block.addMegaPoint();
		assertThat(block.isGhostReviver()).isFalse();
		assertThat(block.isMegaPoint()).isTrue();

		block.addGhostReviver();
		assertThat(block.isGhostReviver()).isTrue();
	}
}
