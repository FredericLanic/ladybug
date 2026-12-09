package com.kycox.game.maze;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class LevelStructureTest {

	@Test
	@DisplayName("par défaut, un niveau n'a ni zone cachée ni porte")
	void noHiddenCellsAndNoDoorsByDefault() {
		var structure = mock(LevelStructure.class, CALLS_REAL_METHODS);

		assertThat(structure.getHiddenCells()).isEmpty();
		assertThat(structure.getDoors()).isEmpty();
	}
}
