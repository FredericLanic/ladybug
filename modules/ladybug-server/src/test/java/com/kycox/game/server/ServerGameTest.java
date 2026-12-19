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

import com.kycox.game.body.LadybugsGroup;
import com.kycox.game.body.ladybug.Ladybug;
import com.kycox.game.constant.game.GameStatus;
import com.kycox.game.engine.controller.NetworkController;
import com.kycox.game.engine.model.ConnectedPlayers;
import com.kycox.game.engine.model.GameLoop;
import com.kycox.game.engine.model.GameModel;
import com.kycox.game.engine.model.PlayerInputs;
import com.kycox.game.protocol.MessageCodec;
import com.kycox.game.protocol.MoveDirection;
import com.kycox.game.protocol.ServerMessage;
import com.kycox.game.tools.GameRandom;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.support.GenericApplicationContext;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;

/**
 * Une partie entière sur le serveur, avec une horloge simulée (étape W2b) : un
 * joueur connecté démarre, se déplace, puis laisse Ladybug perdre ses vies.
 */
@Tag("functional")
class ServerGameTest {
	private static final long BEAT_NANOS = 40_000_000L;

	@TempDir
	private Path saveDirectory;

	private long now;

	@Test
	void aConnectedPlayerPlaysAWholeGame() {
		GameRandom.reseed(42);
		var sent = new ArrayList<ServerMessage>();
		ApplicationContextInitializer<GenericApplicationContext> recordMessages = context -> context
		        .registerBean(MessageSink.class, () -> sent::add);

		try (var context = ServerApplication.builder().initializers(recordMessages)
		        .run("--ladybug.save.dir=" + saveDirectory, "--ladybug.server.autostart=false",
		        "--server.port=0")) {
			var game = context.getBean(GameRegistry.class).open().orElseThrow();
			var model = game.bean(GameModel.class);
			var players = game.bean(ConnectedPlayers.class);
			var loop = new GameLoop(model, () -> now);
			var controller = new NetworkController(loop, players, model);

			playUntil(loop, model::isProgramPresentation);
			loop.submit(() -> {
				players.choose("anna", PlayerInputs.LADYBUG_NAME);
				model.startWithHumanGhosts(Set.of());
			});
			playUntil(loop, () -> status(model) == GameStatus.IN_GAME);
			var start = model.getLadybug().getPosition();

			for (var direction : MoveDirection.values()) {
				controller.move("anna", direction);
				playBeats(loop, 25);
			}
			assertThat(model.getLadybug().getPosition()).isNotEqualTo(start);

			playUntil(loop, model::isProgramPresentation);
		}

		assertThat(sent).filteredOn(ServerMessage.Layout.class::isInstance).isNotEmpty();
		assertThat(sent).filteredOn(ServerMessage.Frame.class::isInstance).hasSizeGreaterThan(100);
		assertEveryMessageSurvivesTheJson(sent);
	}

	/** Quatre joueurs, un Ladybug chacun : la partie démarre, chacun est dans l'équipe, puis elle se termine. */
	@Test
	void aGameWithFourLadybugsStartsAndEnds() {
		GameRandom.reseed(42);
		var sent = new ArrayList<ServerMessage>();
		ApplicationContextInitializer<GenericApplicationContext> recordMessages = context -> context
		        .registerBean(MessageSink.class, () -> sent::add);

		try (var context = ServerApplication.builder().initializers(recordMessages)
		        .run("--ladybug.save.dir=" + saveDirectory, "--ladybug.server.autostart=false",
		        "--server.port=0")) {
			var game = context.getBean(GameRegistry.class).open().orElseThrow();
			var model = game.bean(GameModel.class);
			var players = game.bean(ConnectedPlayers.class);
			var loop = new GameLoop(model, () -> now);

			playUntil(loop, model::isProgramPresentation);
			loop.submit(() -> {
				assertThat(model.chooseLadybugCount(4)).isTrue();
				var names = game.bean(LadybugsGroup.class).getLadybugs().stream().map(Ladybug::getName).toList();
				for (var i = 0; i < names.size(); i++) {
					players.choose("joueur" + i, names.get(i));
				}
				model.startWithHumanGhosts(Set.of());
			});
			playUntil(loop, () -> status(model) == GameStatus.IN_GAME);
			playBeats(loop, 200);

			var team = lastFrame(sent).team();
			assertThat(team).hasSize(4);
			assertThat(team).extracting(ServerMessage.TeamMember::name).doesNotHaveDuplicates();
			assertThat(team).extracting(ServerMessage.TeamMember::color).doesNotHaveDuplicates();

			// personne ne bouge : les fantômes les attrapent, la partie finit
			playUntil(loop, model::isProgramPresentation);
		}

		assertEveryMessageSurvivesTheJson(sent);
	}

	/** Un humain, trois Ladybug de l'ordinateur : les Ladybug de l'ordinateur jouent sans aucune touche. */
	@Test
	void theComputerLadybugsPlayWithoutAnyKey() {
		GameRandom.reseed(42);
		try (var context = ServerApplication.builder()
		        .run("--ladybug.save.dir=" + saveDirectory, "--ladybug.server.autostart=false", "--server.port=0")) {
			var game = context.getBean(GameRegistry.class).open().orElseThrow();
			var model = game.bean(GameModel.class);
			var ladybugs = game.bean(LadybugsGroup.class);
			var loop = new GameLoop(model, () -> now);

			playUntil(loop, model::isProgramPresentation);
			loop.submit(() -> {
				assertThat(model.chooseLadybugCount(4)).isTrue();
				// le premier Ladybug reste à un joueur, les trois autres sont à l'ordinateur
				game.bean(ConnectedPlayers.class).choose("joueur0", PlayerInputs.LADYBUG_NAME);
				ladybugs.getLadybugs().stream().skip(1).forEach(l -> l.setComputed(true));
				model.startWithHumanGhosts(Set.of());
			});
			playUntil(loop, () -> status(model) == GameStatus.IN_GAME);
			var starts = ladybugs.getLadybugs().stream().map(Ladybug::getPosition).toList();
			playBeats(loop, 300);

			var moved = ladybugs.getLadybugs().stream().skip(1).filter(l -> !l.getPosition().equals(starts.get(ladybugs.getLadybugs().indexOf(l)))).count();
			assertThat(moved).as("computer Ladybugs that moved").isEqualTo(3);
			assertThat(ladybugs.getLadybugs().get(0).getPosition()).as("the human, never touched").isEqualTo(starts.get(0));
		}
	}

	private static ServerMessage.Frame lastFrame(List<ServerMessage> messages) {
		return messages.stream().filter(ServerMessage.Frame.class::isInstance).map(ServerMessage.Frame.class::cast)
		        .reduce((first, second) -> second).orElseThrow();
	}

	private static GameStatus status(GameModel model) {
		return model.getCurrentProgramStatus().getGameStatus();
	}

	private void playBeats(GameLoop loop, int beats) {
		for (var i = 0; i < beats; i++) {
			now += BEAT_NANOS;
			loop.wakeUp();
		}
	}

	private void playUntil(GameLoop loop, BooleanSupplier reached) {
		for (var beat = 0; beat < 30_000 && !reached.getAsBoolean(); beat++) {
			playBeats(loop, 1);
		}
		assertThat(reached.getAsBoolean()).isTrue();
	}

	private static void assertEveryMessageSurvivesTheJson(List<ServerMessage> messages) {
		var codec = new MessageCodec();
		assertThat(messages).allSatisfy(
		        message -> assertThat(codec.decodeFromServer(codec.encode(message))).isEqualTo(message));
	}
}
