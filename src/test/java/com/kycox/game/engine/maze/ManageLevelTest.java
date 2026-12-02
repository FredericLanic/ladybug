package com.kycox.game.engine.maze;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.constant.contract.LevelStructure;
import com.kycox.game.constant.level.file.FileLevel;
import com.kycox.game.constant.level.file.LevelParser;
import com.kycox.game.constant.level.generator.GeneratorSettings;
import com.kycox.game.constant.level.generator.LevelGenerator;

class ManageLevelTest {
	private static LevelStructure fileLevel(String name) {
		return new FileLevel(LevelParser.parse(name, "start: 1,1\nregen: 2,1\n---\n####\n#..#\n####"));
	}

	@Test
	@DisplayName("les niveaux des fichiers sont rendus dans l'ordre")
	void fileLevelsInOrder() {
		var first = fileLevel("a");
		var second = fileLevel("b");
		var manage = new ManageLevel(List.of(first, second), n -> fileLevel("inventé"));
		assertThat(manage.getLevel(1)).isSameAs(first);
		assertThat(manage.getLevel(2)).isSameAs(second);
	}

	@Test
	@DisplayName("après le dernier fichier, le niveau est inventé avec le numéro comme graine")
	void inventedLevelUsesNumberAsSeed() {
		var settings = GeneratorSettings.defaults();
		var manage = new ManageLevel(List.of(fileLevel("a")),
		        n -> new FileLevel(LevelGenerator.generate(n, settings)));
		var level = (FileLevel) manage.getLevel(5);
		assertThat(level.file()).isEqualTo(LevelGenerator.generate(5, settings));
	}

	@Test
	@DisplayName("un niveau inventé n'est fabriqué qu'une fois")
	void inventedLevelIsCached() {
		var calls = new AtomicInteger();
		var manage = new ManageLevel(List.of(fileLevel("a")), n -> {
			calls.incrementAndGet();
			return fileLevel("inventé " + n);
		});
		assertThat(manage.getLevel(3)).isSameAs(manage.getLevel(3));
		assertThat(calls).hasValue(1);
	}

	@Test
	@DisplayName("sans inventeur, on rejoue un niveau existant")
	void withoutInventorReplaysExistingLevel() {
		var only = fileLevel("a");
		assertThat(new ManageLevel(List.of(only)).getLevel(7)).isSameAs(only);
	}
}
