package com.kycox.game.server;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.kycox.game.constant.game.GameStatus;
import com.kycox.game.engine.model.ConnectedPlayers;
import com.kycox.game.engine.model.GameLoop;
import com.kycox.game.engine.model.GameModel;

/** Le serveur assemble un jeu complet sans le bureau (étape W2b). */
class ServerApplicationTest {

	@TempDir
	private Path saveDirectory;

	@Test
	void theServerAssemblesAGameThatReachesThePresentation() {
		try (var context = ServerApplication.builder().run("--ladybug.save.dir=" + saveDirectory,
		        "--ladybug.server.autostart=false", "--server.port=0")) {
			assertThat(context.getBeansOfType(ScheduledGameLoop.class)).isEmpty();
			assertThat(context.getBean(GameLoop.class)).isNotNull();
			assertThat(context.getBean(ConnectedPlayers.class)).isNotNull();
			var model = context.getBean(GameModel.class);

			for (var beat = 0; beat < 500 && !model.isProgramPresentation(); beat++) {
				model.beat();
			}

			assertThat(model.isProgramPresentation()).isTrue();
			assertThat(model.getCurrentProgramStatus().getGameStatus()).isNotEqualTo(GameStatus.PROGRAM_START);
		}
	}

	@Test
	void theLoopStartsWithTheServer() {
		try (var context = ServerApplication.builder().run("--ladybug.save.dir=" + saveDirectory, "--server.port=0")) {
			assertThat(context.getBeansOfType(ScheduledGameLoop.class)).hasSize(1);
		}
	}

	@Test
	void theServerServesTheWebPage() throws IOException, InterruptedException {
		try (var context = ServerApplication.builder().run("--ladybug.save.dir=" + saveDirectory,
		        "--ladybug.server.autostart=false", "--server.port=0"); var client = HttpClient.newHttpClient()) {
			var port = context.getEnvironment().getProperty("local.server.port");
			var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/")).build();

			var response = client.send(request, BodyHandlers.ofString());

			assertThat(response.statusCode()).isEqualTo(200);
			assertThat(response.body()).contains("<title>Ladybug by Kykox</title>");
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
