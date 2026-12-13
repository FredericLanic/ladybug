package com.kycox.game.server;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.context.ConfigurableApplicationContext;

import com.kycox.game.constant.game.GameStatus;
import com.kycox.game.engine.model.ConnectedPlayers;
import com.kycox.game.engine.model.GameModel;
import com.kycox.game.maze.repo.LevelRepository;

/** Le serveur assemble un jeu complet sans le bureau (étape W2b). */
class ServerApplicationTest {

	@TempDir
	private Path saveDirectory;

	@Test
	void theServerAloneHoldsNoGame() {
		try (var context = start()) {
			assertThat(context.getBeansOfType(GameModel.class)).isEmpty();
		}
	}

	@Test
	void aNewGameIsAlreadyOnThePresentation() {
		try (var context = start()) {
			var game = context.getBean(GameRegistry.class).open().orElseThrow();
			var model = game.bean(GameModel.class);

			assertThat(game.gameLoop()).isNotNull();
			assertThat(model.isProgramPresentation()).isTrue();
			assertThat(model.getCurrentProgramStatus().getGameStatus()).isNotEqualTo(GameStatus.PROGRAM_START);
		}
	}

	@Test
	void eachGameHasItsOwnObjectsUpToTheLimit() {
		try (var context = start("--ladybug.maxGames=2")) {
			var games = context.getBean(GameRegistry.class);
			var first = games.open().orElseThrow();
			var second = games.open().orElseThrow();

			assertThat(second.bean(GameModel.class)).isNotSameAs(first.bean(GameModel.class));
			assertThat(second.clients()).isNotSameAs(first.clients());
			assertThat(second.room()).isNotSameAs(first.room());
			assertThat(second.bean(ConnectedPlayers.class)).isNotSameAs(first.bean(ConnectedPlayers.class));
			assertThat(games.open()).isEmpty();
			first.bean(LevelRepository.class).saveNumLevel(3);
			assertThat(saveDirectory.resolve("game-1").resolve("numLevel.txt")).exists();
			assertThat(second.bean(LevelRepository.class).getNumLevel()).isZero();

			games.quit(first);

			assertThat(games.open()).isPresent();
		}
	}

	@Test
	void theLoopRunsUnlessTheServerSaysOtherwise() {
		try (var context = ServerApplication.builder().run("--ladybug.save.dir=" + saveDirectory, "--server.port=0")) {
			var game = context.getBean(GameRegistry.class).open().orElseThrow();

			assertThat(game.bean(ScheduledGameLoop.class)).isNotNull();
		}
	}

	private ConfigurableApplicationContext start(String... options) {
		var arguments = new ArrayList<>(List.of("--ladybug.save.dir=" + saveDirectory,
		        "--ladybug.server.autostart=false", "--server.port=0"));
		arguments.addAll(List.of(options));
		return ServerApplication.builder().run(arguments.toArray(String[]::new));
	}

	/**
	 * Sur GitHub, le front n'est pas construit sous Windows ni macOS : le test y est
	 * alors ignoré. Sous Linux il tourne toujours, une page absente le fait échouer.
	 */
	@Test
	void theServerServesTheWebPage() throws IOException, InterruptedException {
		assumeTrue(OS.LINUX.isCurrentOs() || getClass().getResource("/static/index.html") != null,
		        "front non construit sur ce système");
		try (var context = ServerApplication.builder().run("--ladybug.save.dir=" + saveDirectory,
		        "--ladybug.server.autostart=false", "--server.port=0"); var client = HttpClient.newHttpClient()) {
			var port = context.getEnvironment().getProperty("local.server.port");
			var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/")).build();

			var response = client.send(request, BodyHandlers.ofString());

			assertThat(response.statusCode()).isEqualTo(200);
			assertThat(response.body()).contains("<title>Ladybug by Kykox</title>");
			assertThat(response.headers().firstValue("Cache-Control")).hasValue("no-cache");
		}
	}

	@Test
	void theMainMethodStartsTheServer() {
		assertThatCode(() -> ServerApplication.main(
		        new String[] { "--ladybug.save.dir=" + saveDirectory, "--ladybug.server.autostart=false",
		                "--server.port=0" }))
		        .doesNotThrowAnyException();
	}
}
