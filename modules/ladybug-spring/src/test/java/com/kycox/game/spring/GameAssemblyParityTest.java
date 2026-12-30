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
package com.kycox.game.spring;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.xml.XmlBeanDefinitionReader;
import org.springframework.context.ApplicationListener;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.context.support.PropertySourcesPlaceholderConfigurer;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.core.env.MapPropertySource;
import org.springframework.test.util.ReflectionTestUtils;

import com.kycox.game.assembly.AssembledGame;
import com.kycox.game.assembly.AssemblySettings;
import com.kycox.game.assembly.GameAssembly;
import com.kycox.game.body.ladybug.Ladybug;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.engine.event.EventGameModel;
import com.kycox.game.engine.message.LadybugMessagesBundle;
import com.kycox.game.engine.model.GameModel;
import com.kycox.game.engine.model.PlayerInputs;
import com.kycox.game.tools.Position;
import com.kycox.game.snapshot.GameSnapshot;
import com.kycox.game.tools.GameRandom;

/**
 * La partie assemblée à la main ({@link GameAssembly}) et celle de Spring sont la
 * même. Les réglages des personnages existent en XML et en Java : ce test échoue
 * dès qu'ils divergent.
 */
@Tag("integration")
class GameAssemblyParityTest {
	private static final long SEED = 20261230L;
	private static final int BEATS = 6_000;
	private static final int BEATS_PER_ORDER = 17;
	private static final List<Position> DIRECTIONS = List.of(GameMainConstants.POINT_LEFT,
	        GameMainConstants.POINT_UP, GameMainConstants.POINT_RIGHT, GameMainConstants.POINT_DOWN);

	@TempDir
	private Path directory;

	private final List<GameSnapshot> springSnapshots = new ArrayList<>();
	private final List<GameSnapshot> assembledSnapshots = new ArrayList<>();
	private GenericApplicationContext context;
	private AssembledGame spring;
	private AssembledGame assembled;

	@BeforeEach
	void assembleBothGames() {
		context = springContext(directory.resolve("spring"));
		spring = new AssembledGame(context.getBean(GameModel.class), context.getBean(PlayerInputs.class));
		assembled = GameAssembly.assemble(new AssemblySettings(directory.resolve("assembled"), Path.of(""),
		        context.getBean(LadybugMessagesBundle.class),
		        (model, snapshot) -> assembledSnapshots.add(snapshot)));
	}

	@AfterEach
	void closeSpring() {
		context.close();
	}

	private GenericApplicationContext springContext(Path saveDirectory) {
		var application = new GenericApplicationContext();
		application.getEnvironment().getPropertySources()
		        .addFirst(new MapPropertySource("test", Map.of("ladybug.save.dir", saveDirectory.toString())));
		application.registerBean(PropertySourcesPlaceholderConfigurer.class);
		application.registerBean("messageSource", ResourceBundleMessageSource.class, () -> {
			var messages = new ResourceBundleMessageSource();
			messages.setBasename("messages");
			messages.setDefaultEncoding("UTF-8");
			return messages;
		});
		new XmlBeanDefinitionReader(application).loadBeanDefinitions("classpath:application-context.xml");
		application.addApplicationListener(
		        (ApplicationListener<EventGameModel>) event -> springSnapshots.add(event.getSnapshot()));
		application.refresh();
		return application;
	}

	@Test
	@DisplayName("les deux parties ont les mêmes réglages, jusque dans leurs états")
	void bothGamesHaveTheSameSettings() {
		assertThat(assembled.model()).usingRecursiveComparison()
		        // chaque partie a son destinataire de photos et son dossier de sauvegarde
		        .ignoringFields("snapshotPublisher")
		        .ignoringFieldsMatchingRegexes(".*\\.saveDirectory").isEqualTo(spring.model());
	}

	@Test
	@DisplayName("les deux parties partagent les mêmes objets de la même façon")
	void bothGamesShareTheirSpeedFunctionsAlike() {
		var expected = List.of(0, 1, 2, 3, 4, 4, 4, 4, 4);

		assertThat(sharing(spring.model())).isEqualTo(expected);
		assertThat(sharing(assembled.model())).isEqualTo(expected);
	}

	/**
	 * Les fonctions de vitesse des quatre fantômes, des quatre Ladybug et de la rage
	 * de Krok, numérotées dans l'ordre où elles apparaissent : deux fois le même
	 * numéro veut dire le même objet.
	 */
	private static List<Integer> sharing(GameModel model) {
		var functions = new ArrayList<Object>();
		model.getGroupGhosts().getGhosts().forEach(ghost -> functions.add(ghost.getSpeedFunction()));
		// les quatre Ladybug, y compris ceux qui ne jouent pas
		@SuppressWarnings("unchecked")
		var ladybugs = (List<Ladybug>) ReflectionTestUtils.getField(model.getLadybugs(), "all");
		ladybugs.forEach(ladybug -> functions.add(ladybug.getSpeedFunction()));
		var krok = model.getGroupGhosts().getGhosts().get(1);
		var rage = ReflectionTestUtils.getField(krok, "speedPolicy");
		functions.add(ReflectionTestUtils.getField(rage, "ladybugSpeedFunction"));
		var numbers = new IdentityHashMap<Object, Integer>();
		return functions.stream().map(function -> numbers.computeIfAbsent(function, key -> numbers.size())).toList();
	}

	@ParameterizedTest(name = "depuis le niveau {0}")
	@ValueSource(ints = { 1, 8, 9, 22 })
	@DisplayName("avec la même graine et les mêmes ordres, les deux parties donnent les mêmes photos")
	void bothGamesTakeTheSameSnapshots(int startLevel) {
		play(spring, startLevel);
		play(assembled, startLevel);

		assertThat(assembledSnapshots).hasSameSizeAs(springSnapshots).hasSizeGreaterThanOrEqualTo(BEATS);
		for (var beat = 0; beat < springSnapshots.size(); beat++) {
			assertThat(assembledSnapshots.get(beat)).as("battement %d", beat).isEqualTo(springSnapshots.get(beat));
		}
		assertThat(springSnapshots).as("la partie a bien été jouée").anyMatch(snapshot -> snapshot.score() > 0);
	}

	/** Joue en solo, en changeant de direction à intervalles réguliers. */
	private static void play(AssembledGame game, int startLevel) {
		GameRandom.reseed(SEED);
		var model = game.model();
		for (var beat = 0; beat < BEATS; beat++) {
			if (model.isProgramPresentation()) {
				model.chooseSettings(false, startLevel, true);
				model.startGame();
			}
			if (beat % BEATS_PER_ORDER == 0) {
				game.inputs().ladybug().request(DIRECTIONS.get((beat / BEATS_PER_ORDER) % DIRECTIONS.size()));
			}
			model.beat();
		}
	}
}
