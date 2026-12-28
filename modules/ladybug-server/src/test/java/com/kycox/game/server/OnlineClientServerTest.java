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
package com.kycox.game.server;

import static org.assertj.core.api.Assertions.assertThat;

import com.kycox.game.client.AccessGate;
import com.kycox.game.client.AccessResult;
import com.kycox.game.client.OnlineSession;
import com.kycox.game.client.ServerAddress;
import com.kycox.game.client.WebSocketTransport;
import com.kycox.game.constant.game.GameStatus;
import com.kycox.game.engine.model.PlayerInputs;
import com.kycox.game.protocol.GameSettings;
import com.kycox.game.protocol.ServerMessage;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.net.http.HttpClient;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

/** Le client Java du bureau face au vrai serveur, code d'accès compris (tranche 7). */
@Timeout(90)
@Tag("functional")
class OnlineClientServerTest {

	private static final Duration TIMEOUT = Duration.ofSeconds(20);

	@TempDir
	private Path saveDirectory;

	@Test
	void twoDesktopsShareASessionAndPlay() throws Exception {
		try (var context = ServerApplication.builder().run("--ladybug.save.dir=" + saveDirectory, "--server.port=0",
		        "--ladybug.access.code=coccinelle-42", "--ladybug.access.secureCookie=true");
		        var http = HttpClient.newHttpClient()) {
			var server = ServerAddress.of("http://localhost:" + context.getEnvironment().getProperty("local.server.port"));
			var host = connect(http, server);
			var guest = connect(http, server);
			var frames = new ArrayList<ServerMessage.Frame>();

			await(host, frames, () -> host.place() == OnlineSession.Place.SHARED);
			host.createSession(2, new GameSettings(false, 1));
			await(host, frames, () -> host.code().isPresent() && host.lobby().isPresent());
			await(guest, frames, () -> guest.place() == OnlineSession.Place.SHARED);
			guest.joinSession(host.code().orElseThrow());
			await(host, frames, () -> host.lobby().orElseThrow().players().size() == 2);

			host.chooseCharacter(PlayerInputs.LADYBUG_NAME);
			host.ready(true);
			// à deux joueurs attendus, la salle a donné d'office un personnage à l'invité : il confirme aussi
			guest.ready(true);
			await(host, frames, () -> host.lobby().orElseThrow().canStart());
			host.launch();
			frames.clear();
			await(host, frames, () -> frames.stream().anyMatch(frame -> frame.status() == GameStatus.IN_GAME
			        && !frame.ladybugs().isEmpty()) && frames.size() > 60);

			assertThat(host.isLost()).isFalse();
			assertThat(host.rejection()).isEmpty();
			host.disconnect();
			guest.disconnect();
		}
	}

	@Test
	void aProtectedServerAsksADesktopWithoutCodeForOne() throws Exception {
		try (var context = ServerApplication.builder().run("--ladybug.save.dir=" + saveDirectory, "--server.port=0",
		        "--ladybug.access.code=coccinelle-42");
		        var http = HttpClient.newHttpClient()) {
			var server = ServerAddress.of("http://localhost:" + context.getEnvironment().getProperty("local.server.port"));

			assertThat(new AccessGate(http, TIMEOUT).open(server, ""))
			        .isEqualTo(new AccessResult.Refused(AccessResult.Reason.CODE_REQUIRED));
		}
	}

	@Test
	void anOpenServerLetsInADesktopWithoutCode() throws Exception {
		try (var context = ServerApplication.builder().run("--ladybug.save.dir=" + saveDirectory, "--server.port=0");
		        var http = HttpClient.newHttpClient()) {
			var server = ServerAddress.of("http://localhost:" + context.getEnvironment().getProperty("local.server.port"));

			assertThat(new AccessGate(http, TIMEOUT).open(server, ""))
			        .isEqualTo(new AccessResult.Granted(Optional.empty()));
		}
	}

	@Test
	void anOpenServerLetsInADesktopThatStillHasACode() throws Exception {
		try (var context = ServerApplication.builder().run("--ladybug.save.dir=" + saveDirectory, "--server.port=0");
		        var http = HttpClient.newHttpClient()) {
			var server = ServerAddress.of("http://localhost:" + context.getEnvironment().getProperty("local.server.port"));

			assertThat(new AccessGate(http, TIMEOUT).open(server, "coccinelle-42"))
			        .isEqualTo(new AccessResult.Granted(Optional.empty()));
		}
	}

	private static OnlineSession connect(HttpClient http, ServerAddress server) throws Exception {
		var access = new AccessGate(http, TIMEOUT).open(server, "coccinelle-42");
		assertThat(access).isInstanceOf(AccessResult.Granted.class);
		var session = new OnlineSession();
		var transport = WebSocketTransport
		        .connect(http, server, ((AccessResult.Granted) access).cookie(), TIMEOUT, session)
		        .get(TIMEOUT.toSeconds(), TimeUnit.SECONDS);
		session.start(transport);
		return session;
	}

	/** Lit les messages jusqu'à ce que la condition soit vraie, en gardant les images. */
	private static void await(OnlineSession session, List<ServerMessage.Frame> frames, BooleanSupplier condition)
	        throws InterruptedException {
		var deadline = System.nanoTime() + TIMEOUT.toNanos();
		do {
			session.drain().stream().filter(ServerMessage.Frame.class::isInstance)
			        .map(ServerMessage.Frame.class::cast).forEach(frames::add);
			if (condition.getAsBoolean()) {
				return;
			}
			Thread.sleep(20);
		} while (System.nanoTime() < deadline);
		assertThat(condition.getAsBoolean()).as("attendu avant %s", TIMEOUT).isTrue();
	}
}
