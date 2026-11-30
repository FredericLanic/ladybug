package com.kycox.game.engine.maze;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class BorderTest {

	@ParameterizedTest
	@EnumSource(Border.class)
	@DisplayName("Le côté opposé de l'opposé est le côté de départ")
	void oppositeOfOppositeIsItself(Border border) {
		assertThat(border.opposite().opposite()).isEqualTo(border);
		assertThat(border.opposite()).isNotEqualTo(border);
	}

	@ParameterizedTest
	@EnumSource(Border.class)
	@DisplayName("Le déplacement du côté opposé est l'inverse du déplacement")
	void oppositeMovesTheOtherWay(Border border) {
		assertThat(border.opposite().dx()).isEqualTo(-border.dx());
		assertThat(border.opposite().dy()).isEqualTo(-border.dy());
	}

	@ParameterizedTest
	@EnumSource(Border.class)
	@DisplayName("Chaque côté déplace d'exactement une case, sur un seul axe")
	void movesOneCellOnOneAxis(Border border) {
		assertThat(Math.abs(border.dx()) + Math.abs(border.dy())).isEqualTo(1);
	}
}
