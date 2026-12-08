package com.kycox.game.constant.level.file;

import com.kycox.game.engine.maze.FileLevel;
import static org.assertj.core.api.Assertions.assertThat;


import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.tools.Position;

class FileLevelTest {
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
