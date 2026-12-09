package com.kycox.game.engine.message;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Les messages passagers affichés au joueur : chacun vient de sa clé, et on les lit un par un,
 * dans l'ordre où ils sont arrivés.
 */
class GameMessagingTest {
	private LadybugMessagesBundle bundle;
	private GameMessaging messaging;

	@BeforeEach
	void setUp() {
		bundle = mock(LadybugMessagesBundle.class);
		when(bundle.getMessage(org.mockito.ArgumentMatchers.anyString())).thenAnswer(call -> "<" + call.getArgument(0) + ">");
		messaging = new GameMessaging(bundle);
	}

	@Test
	@DisplayName("sans message, get() rend une chaîne vide")
	void noMessageMeansEmptyText() {
		assertThat(messaging.get()).isEmpty();
	}

	@Test
	@DisplayName("les messages sortent un par un, dans l'ordre d'arrivée")
	void messagesComeOutOneByOneInOrder() {
		messaging.addIamLadybug();
		messaging.addIamGhost();

		assertThat(messaging.get()).isEqualTo("<msg.iAmLadybug>");
		assertThat(messaging.get()).isEqualTo("<msg.iAmGhost>");
		assertThat(messaging.get()).isEmpty();
	}

	@ParameterizedTest(name = "{0} → {1}")
	@CsvSource({ "pauseOn, msg.gameInPause", "pauseOff, msg.heyWeGo", "twoPlayers, msg.twoPlayersMode",
	        "onePlayer, msg.onePlayerMode", "soundOn, msg.soundOn", "soundOff, msg.soundOff",
	        "xboxLadybugOn, msg.xboxLadybugConnection", "xboxLadybugOff, msg.xboxLadybugDisconnection",
	        "xboxGhostOn, msg.xboxGhostConnection", "xboxGhostOff, msg.xboxGhostDisconnection" })
	@DisplayName("chaque événement demande le message de sa clé")
	void eachEventAsksForItsKey(String event, String key) {
		switch (event) {
		case "pauseOn" -> messaging.addGameInPause(true);
		case "pauseOff" -> messaging.addGameInPause(false);
		case "twoPlayers" -> messaging.addPlayerMode(true);
		case "onePlayer" -> messaging.addPlayerMode(false);
		case "soundOn" -> messaging.addSoundMode(true);
		case "soundOff" -> messaging.addSoundMode(false);
		case "xboxLadybugOn" -> messaging.addXboxLadybugConnected();
		case "xboxLadybugOff" -> messaging.addXboxLadybugDisconnected();
		case "xboxGhostOn" -> messaging.addXboxGhostConnected();
		case "xboxGhostOff" -> messaging.addXboxGhostDisconnected();
		default -> throw new IllegalArgumentException(event);
		}

		assertThat(messaging.get()).isEqualTo("<" + key + ">");
	}

	@Test
	@DisplayName("manette perdue : Ladybug s'appelle « cox » dans le message")
	void aLostPadNamesLadybugCox() {
		when(bundle.getMessage("msg.padLost")).thenReturn("manette {0} : {1} attend");

		messaging.addPadLost(2, "Ladybug");

		assertThat(messaging.get()).isEqualTo("manette 2 : cox attend");
	}

	@Test
	@DisplayName("manette perdue : un fantôme est nommé en minuscules")
	void aLostPadNamesAGhostInLowerCase() {
		when(bundle.getMessage("msg.padLost")).thenReturn("manette {0} : {1} attend");

		messaging.addPadLost(3, "Inky");

		assertThat(messaging.get()).isEqualTo("manette 3 : inky attend");
	}
}
