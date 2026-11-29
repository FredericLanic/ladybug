package com.kycox.game.constant.level.file;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.kycox.game.constant.contract.LevelStructure;
import com.kycox.game.testutil.LevelFixtures;
import com.kycox.game.tools.Position;

class FileLevelTest {
	static Stream<Arguments> legacyLevels() {
		return LevelFixtures.activeLevels().stream().map(l -> Arguments.of(LevelFixtures.nameOf(l), l));
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("legacyLevels")
	@DisplayName("Un FileLevel donne exactement les mêmes cases, départs et téléportations que l'ancien niveau")
	void sameAsLegacyLevel(String name, LevelStructure legacy) {
		var converted = new FileLevel(LegacyLevelConverter.toLevelFile(name, legacy));
		assertSameLevel(legacy, converted);
	}

	/** Compare deux niveaux : taille, départs, téléportations, méga-gommes et chaque case. */
	static void assertSameLevel(LevelStructure legacy, LevelStructure converted) {
		assertThat(converted.getNbrBlocksByLine()).isEqualTo(legacy.getNbrBlocksByLine());
		assertThat(converted.getNbrLines()).isEqualTo(legacy.getNbrLines());
		assertThat(converted.getInitLadybugBlockPos()).isEqualTo(legacy.getInitLadybugBlockPos());
		assertThat(converted.getGhostRegenerateBlockPoint()).isEqualTo(legacy.getGhostRegenerateBlockPoint());
		assertThat(converted.getNbrMegaPoints()).isEqualTo(legacy.getNbrMegaPoints());
		assertThat(converted.getTeleportPoints()).isEqualTo(legacy.getTeleportPoints());
		var expected = legacy.getLstBlocks();
		var actual = converted.getLstBlocks();
		assertThat(actual).hasSameSizeAs(expected);
		for (var i = 0; i < expected.size(); i++) {
			assertThat(actual.get(i).getContent()).as("contenu de la case %d", i).isEqualTo(expected.get(i).getContent());
			assertThat(actual.get(i).getCoordinate()).as("position de la case %d", i)
			        .isEqualTo(expected.get(i).getCoordinate());
		}
	}

	@Test
	@DisplayName("une méga-gomme écrite « o » dans la grille est posée, une case vide n'a pas de gomme")
	void fixedMegaGumAndEmptyCell() {
		var file = LevelParser.parse("t", "start: 1,1\nregen: 2,1\nmegagums: 1\n---\n#####\n#.o #\n#####");
		var level = new FileLevel(file);
		var blocks = level.getLstBlocks();
		assertThat(blocks.get(5 + 2).isMegaPoint()).isTrue();
		assertThat(blocks.get(5 + 2).isPoint()).isTrue();
		assertThat(blocks.get(5 + 3).isPoint()).isFalse();
		assertThat(blocks.get(5 + 3).isNotAccessible()).isFalse();
		assertThat(level.getNbrMegaPoints()).isEqualTo(1);
		assertThat(level.getInitLadybugBlockPos()).isEqualTo(new Position(1, 1));
	}
}
