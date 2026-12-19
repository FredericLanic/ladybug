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

import com.kycox.game.constant.game.GameStatus;
import com.kycox.game.engine.model.PlayerInputs;
import com.kycox.game.protocol.ClientMessage;
import com.kycox.game.protocol.GameSettings;
import com.kycox.game.protocol.MessageCodec;
import com.kycox.game.protocol.MoveDirection;
import com.kycox.game.protocol.Protocol;
import com.kycox.game.protocol.RejectionReason;
import com.kycox.game.protocol.ServerMessage;
import com.kycox.game.tools.GameRandom;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

/**
 * Une partie jouée à travers un vrai WebSocket (étape W3), avec la vraie boucle.
 * Il note aussi la taille des messages, au niveau 1 (le plus de gommes).
 */
@Timeout(60)
@Tag("functional")
class WebSocketGameTest {
	private static final Logger logger = LoggerFactory.getLogger(WebSocketGameTest.class);

	@TempDir
	private Path saveDirectory;

	private final MessageCodec codec = new MessageCodec();

	@Test
	void aBrowserStartsAGameAndMovesLadybug() throws Exception {
		GameRandom.reseed(42);
		try (var context = ServerApplication.builder().run("--ladybug.save.dir=" + saveDirectory,
		        "--server.port=0"); var client = HttpClient.newHttpClient()) {
			var address = URI.create("ws://localhost:" + context.getEnvironment().getProperty("local.server.port")
			        + WebSocketConfiguration.PATH);
			playThrough(client, address);
		}
	}

	@Test
	void twoBrowsersShareASessionThenOneGoesSolo() throws Exception {
		try (var context = ServerApplication.builder().run("--ladybug.save.dir=" + saveDirectory, "--server.port=0");
		        var client = HttpClient.newHttpClient()) {
			var address = URI.create("ws://localhost:" + context.getEnvironment().getProperty("local.server.port")
			        + WebSocketConfiguration.PATH);
			var host = new Browser(client, address);
			host.send(new ClientMessage.Hello(Protocol.VERSION));
			host.next(ServerMessage.Welcome.class);

			// il quitte la partie commune pour une session à code
			host.send(new ClientMessage.CreateSession(2, new GameSettings(false, 1)));
			var code = host.next(ServerMessage.SessionCreated.class).code();
			var guest = new Browser(client, address);
			guest.send(new ClientMessage.Hello(Protocol.VERSION));
			guest.send(new ClientMessage.JoinSession(code));

			assertThat(host.lobbyWith(2).players()).extracting(ServerMessage.Player::name)
			        .containsExactly("joueur-1", "joueur-2");
			host.send(new ClientMessage.Leave());
			assertThat(guest.lobbyWith(1).players()).singleElement()
			        .satisfies(player -> assertThat(player.organizer()).isTrue());

			guest.send(new ClientMessage.PlaySolo(new GameSettings(true, 3)));

			var frame = guest.frameWith(GameStatus.IN_GAME);
			assertThat(frame.numLevel()).isEqualTo(3);
			// case cochée, mais en solo pas de lampe avant le niveau 4
			assertThat(frame.litLampMode()).isFalse();
			host.socket.sendClose(WebSocket.NORMAL_CLOSURE, "").get(5, TimeUnit.SECONDS);
			guest.socket.sendClose(WebSocket.NORMAL_CLOSURE, "").get(5, TimeUnit.SECONDS);
		}
	}

	private void playThrough(HttpClient client, URI address) throws Exception {
		var player = new Browser(client, address);
		player.send(new ClientMessage.Hello(Protocol.VERSION));
		assertThat(player.next(ServerMessage.class))
		        .isEqualTo(new ServerMessage.Welcome(Protocol.VERSION, "joueur-1"));
		assertThat(player.next(ServerMessage.Layout.class).cells()).isNotEmpty();

		// la partie commune se regarde seulement
		player.send(new ClientMessage.ChooseCharacter(PlayerInputs.LADYBUG_NAME));
		assertThat(player.next(ServerMessage.Rejected.class).reason()).isEqualTo(RejectionReason.CHARACTER_UNAVAILABLE);

		player.send(new ClientMessage.CreateSession(1, new GameSettings(false, 1)));
		var layout = player.next(ServerMessage.Layout.class);
		var code = player.next(ServerMessage.SessionCreated.class).code();
		player.send(new ClientMessage.ChooseCharacter(PlayerInputs.LADYBUG_NAME));
		player.send(new ClientMessage.Ready(true));
		player.send(new ClientMessage.Start());
		var frame = player.frameWith(GameStatus.IN_GAME);
		var start = frame.ladybugs().get(0).position();
		logger.info("Message sizes in bytes: layout {}, frame {}, ghosts in the frame {}", size(layout), size(frame),
		        new ObjectMapper().writeValueAsBytes(frame.ghosts()).length);
		var runtime = Runtime.getRuntime();
		logger.info("Memory used by the running server and its test client: {} MB",
		        (runtime.totalMemory() - runtime.freeMemory()) / (1024 * 1024));

		for (var turn = 0; turn < 40 && frame.ladybugs().get(0).position().equals(start); turn++) {
			player.send(new ClientMessage.Move(MoveDirection.values()[turn % 4]));
			for (var i = 0; i < 5; i++) {
				frame = player.next(ServerMessage.Frame.class);
			}
		}
		assertThat(frame.ladybugs().get(0).position()).isNotEqualTo(start);

		// un second navigateur rejoint la session en cours de partie : accueil, labyrinthe, puis l'état
		var late = new Browser(client, address);
		late.send(new ClientMessage.Hello(Protocol.VERSION));
		assertThat(late.next(ServerMessage.class)).isInstanceOf(ServerMessage.Welcome.class);
		assertThat(late.next(ServerMessage.class)).isInstanceOf(ServerMessage.Layout.class);
		late.send(new ClientMessage.JoinSession(code));
		late.next(ServerMessage.Welcome.class);
		assertThat(late.next(ServerMessage.Layout.class).cells()).isNotEmpty();
		late.frameWith(GameStatus.IN_GAME);
		late.socket.sendClose(WebSocket.NORMAL_CLOSURE, "").get(5, TimeUnit.SECONDS);
		player.socket.sendClose(WebSocket.NORMAL_CLOSURE, "").get(5, TimeUnit.SECONDS);
	}

	private int size(ServerMessage message) {
		return codec.encode(message).getBytes(StandardCharsets.UTF_8).length;
	}

	/** Le client Java de test : il range les messages reçus dans une file. */
	private class Browser implements WebSocket.Listener {
		private final BlockingQueue<ServerMessage> received = new LinkedBlockingQueue<>();
		private final StringBuilder parts = new StringBuilder();
		private ObjectNode lastFrame;
		private final WebSocket socket;

		Browser(HttpClient client, URI address) throws Exception {
			socket = client.newWebSocketBuilder().connectTimeout(Duration.ofSeconds(5)).buildAsync(address, this)
			        .get(10, TimeUnit.SECONDS);
		}

		@Override
		public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
			parts.append(data);
			if (last) {
				try {
					received.add(codec.decodeFromServer(assemble(parts.toString())));
				} catch (JsonProcessingException e) {
					throw new IllegalStateException("Message illisible", e);
				}
				parts.setLength(0);
			}
			webSocket.request(1);
			return null;
		}

		/**
		 * Comme le navigateur : une image en différence est recollée sur la dernière image
		 * complète. Les sons et les messages de score absents veulent dire « aucun ».
		 */
		private String assemble(String json) throws JsonProcessingException {
			var mapper = new ObjectMapper();
			var tree = mapper.readTree(json);
			var type = tree.path("type").asText();
			if ("frame".equals(type)) {
				lastFrame = (ObjectNode) tree.deepCopy();
				return json;
			}
			if (!"frameDelta".equals(type)) {
				return json;
			}
			var merged = lastFrame.deepCopy();
			merged.putArray("sounds");
			merged.putArray("scoreMessages");
			tree.fields().forEachRemaining(field -> merged.set(field.getKey(), field.getValue()));
			merged.put("type", "frame");
			lastFrame = merged.deepCopy();
			return mapper.writeValueAsString(merged);
		}

		void send(ClientMessage message) throws Exception {
			socket.sendText(codec.encode(message), true).get(5, TimeUnit.SECONDS);
		}

		/** Le prochain message de ce type ; les autres sont passés. */
		<T extends ServerMessage> T next(Class<T> type) throws InterruptedException {
			ServerMessage message;
			do {
				message = received.poll(20, TimeUnit.SECONDS);
				assertThat(message).as("message %s", type.getSimpleName()).isNotNull();
			} while (!type.isInstance(message));
			return type.cast(message);
		}

		/** La prochaine salle qui compte ce nombre de personnes. */
		ServerMessage.LobbyState lobbyWith(int players) throws InterruptedException {
			var lobby = next(ServerMessage.LobbyState.class);
			while (lobby.players().size() != players) {
				lobby = next(ServerMessage.LobbyState.class);
			}
			return lobby;
		}

		ServerMessage.Frame frameWith(GameStatus status) throws InterruptedException {
			var frame = next(ServerMessage.Frame.class);
			while (frame.status() != status) {
				frame = next(ServerMessage.Frame.class);
			}
			return frame;
		}
	}
}
