package com.kycox.game.constant.level.file;

import com.kycox.game.engine.maze.LevelsConfiguration;
import com.kycox.game.engine.maze.FileLevel;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.tools.Position;

class LevelsConfigurationTest {
	@Test
	@DisplayName("ManageLevel sert les niveaux lus dans les fichiers ; le niveau 1 garde ses départs d'origine")
	void manageLevelServesFileLevels() {
		var manageLevel = new LevelsConfiguration().manageLevel();
		var first = manageLevel.getLevel(1);
		assertThat(first).isInstanceOf(FileLevel.class);
		assertThat(first.getInitLadybugBlockPos()).isEqualTo(new Position(7, 11));
		assertThat(first.getGhostRegenerateBlockPoint()).isEqualTo(new Position(7, 2));
		assertThat(first.getTeleportPoints()).containsEntry(new Position(0, 7), new Position(14, 7))
		        .containsEntry(new Position(14, 7), new Position(0, 7));
		assertThat(first.getNbrMegaPoints()).isEqualTo(2);
	}
}
