package com.kycox.game.constant.level.file;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.testutil.LevelFixtures;

class LevelsConfigurationTest {
	@Test
	@DisplayName("ManageLevel donne les 8 niveaux du jeu, dans l'ordre, identiques aux anciens niveaux Java")
	void manageLevelServesTheEightLevelsInOrder() {
		var manageLevel = new LevelsConfiguration().manageLevel();
		var legacyLevels = LevelFixtures.activeLevels();
		for (var number = 1; number <= legacyLevels.size(); number++) {
			FileLevelTest.assertSameLevel(legacyLevels.get(number - 1), manageLevel.getLevel(number));
		}
		assertThat(manageLevel.getLevel(1)).isInstanceOf(FileLevel.class);
	}
}
