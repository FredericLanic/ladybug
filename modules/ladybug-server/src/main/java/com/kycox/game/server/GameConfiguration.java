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

import java.util.List;
import java.util.concurrent.Executors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.support.PropertySourcesPlaceholderConfigurer;

import com.kycox.game.constant.sounds.Sounds;
import com.kycox.game.engine.sound.SoundDurations;
import com.kycox.game.body.GhostsGroup;
import com.kycox.game.body.LadybugsGroup;
import com.kycox.game.body.ghost.Ghost;
import com.kycox.game.engine.controller.NetworkController;
import com.kycox.game.engine.controller.WaitingRoom;
import com.kycox.game.engine.model.ConnectedPlayers;
import com.kycox.game.engine.model.GameLoop;
import com.kycox.game.engine.model.GameModel;
import com.kycox.game.engine.model.Lobby;
import com.kycox.game.engine.model.PlayerInputs;
import com.kycox.game.protocol.MessageCodec;

/**
 * Les objets propres à une partie du serveur, en plus de ceux du jeu.
 *
 * <p>Sans {@code @Configuration} : le serveur ne doit pas la trouver par son
 * scan, {@link GameFactory} l'ajoute au contexte de chaque partie.
 */
public class GameConfiguration {

	/** Résout les {@code ${…}} du XML : un contexte enfant n’hérite pas de celui du serveur. */
	@Bean
	public static PropertySourcesPlaceholderConfigurer placeholders() {
		return new PropertySourcesPlaceholderConfigurer();
	}

	@Bean
	public ClientSessions clientSessions(MessageCodec messageCodec, ConnectedPlayers connectedPlayers) {
		return new ClientSessions(messageCodec, player -> connectedPlayers.characterOf(player).orElse(null));
	}

	@Bean
	public GameLoop gameLoop(GameModel gameModel) {
		return new GameLoop(gameModel);
	}

	/**
	 * La boucle est lancée par {@link GameFactory} et s'arrête avec la partie. Les tests la coupent
	 * avec {@code ladybug.server.autostart=false} pour rester maîtres du temps.
	 */
	@Bean(destroyMethod = "stop")
	@ConditionalOnProperty(name = "ladybug.server.autostart", matchIfMissing = true)
	public ScheduledGameLoop scheduledGameLoop(GameLoop gameLoop) {
		return new ScheduledGameLoop(gameLoop, Executors.newSingleThreadScheduledExecutor());
	}

	@Bean
	public NetworkController networkController(GameLoop gameLoop, ConnectedPlayers connectedPlayers,
	        GameModel gameModel) {
		return new NetworkController(gameLoop, connectedPlayers, gameModel);
	}

	@Bean
	public WaitingRoom waitingRoom(GameLoop gameLoop, ConnectedPlayers connectedPlayers, GameModel gameModel,
	        LadybugsGroup ladybugs, GhostsGroup groupGhosts, Lobby lobby, List<MessageSink> sinks, SoundDurations soundDurations) {
		return new WaitingRoom(gameLoop, connectedPlayers, gameModel, ladybugs,
		        () -> groupGhosts.getGhosts().stream().map(Ghost::getName).toList(), 1 + lobby.maxHumanGhosts(),
		        message -> sinks.forEach(sink -> sink.send(message)),
		        (character, message) -> sinks.forEach(sink -> sink.sendToCharacter(character, message)),
		        soundDurations.of(Sounds.GAME_BEGIN_LEVEL));
	}

	@Bean
	public MessageFactory messageFactory(@Value("${ladybug.debug:false}") boolean debug) {
		return new MessageFactory(debug);
	}

	@Bean
	public GameBroadcaster gameBroadcaster(MessageFactory messageFactory, List<MessageSink> sinks) {
		return new GameBroadcaster(messageFactory, sinks);
	}

	@Bean
	public ConnectedPlayers connectedPlayers(GhostsGroup groupGhosts, LadybugsGroup ladybugs, PlayerInputs playerInputs,
	        Lobby lobby) {
		return new ConnectedPlayers(groupGhosts, ladybugs, playerInputs, lobby);
	}
}
