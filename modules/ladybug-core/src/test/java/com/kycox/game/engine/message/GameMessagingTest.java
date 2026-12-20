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
	@DisplayName("manette perdue : Ladybug porte son nom dans la langue du joueur")
	void aLostPadNamesLadybugCox() {
		when(bundle.getMessage("msg.padLost")).thenReturn("manette {0} : {1} attend");

		when(bundle.getMessage("msg.ladybug")).thenReturn("cox");

		messaging.addPadLost(2, "Ladybug");

		assertThat(messaging.get()).isEqualTo("manette 2 : cox attend");
	}

	@Test
	@DisplayName("fantôme repris ou rendu : le message le nomme")
	void aGhostTakenOverOrReturnedIsNamed() {
		when(bundle.getMessage("msg.ghostTakenOver")).thenReturn("{0} : l''ordi le reprend");
		when(bundle.getMessage("msg.ghostReturned")).thenReturn("{0} revient");

		messaging.addGhostTakenOver("Krok");
		messaging.addGhostReturned("Krok");

		assertThat(messaging.get()).isEqualTo("krok : l'ordi le reprend");
		assertThat(messaging.get()).isEqualTo("krok revient");
	}

	@Test
	@DisplayName("manette perdue : un fantôme est nommé en minuscules")
	void aLostPadNamesAGhostInLowerCase() {
		when(bundle.getMessage("msg.padLost")).thenReturn("manette {0} : {1} attend");

		messaging.addPadLost(3, "Blub");

		assertThat(messaging.get()).isEqualTo("manette 3 : blub attend");
	}
}
