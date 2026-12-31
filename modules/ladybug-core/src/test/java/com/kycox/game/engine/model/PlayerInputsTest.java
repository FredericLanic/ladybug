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
package com.kycox.game.engine.model;

import static org.assertj.core.api.Assertions.assertThat;

import com.kycox.game.body.GhostsGroup;
import com.kycox.game.body.LadybugsGroup;
import com.kycox.game.body.ghost.Ghost;
import com.kycox.game.body.ghost.GhostColor;
import com.kycox.game.body.ladybug.Ladybug;
import com.kycox.game.input.InputSource;
import com.kycox.game.testutil.Ghosts;
import com.kycox.game.tools.GameMainConstants;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

/**
 * Où trouver la boîte aux lettres de chaque joueur (étape 5.2) : celle du
 * fantôme humain n'existe qu'en mode 2 joueurs, et repart vide.
 */
class PlayerInputsTest {
	private final Ghost krok = Ghosts.named("Krok");
	private final Ghost fizz = Ghosts.named("Fizz");
	private final GhostsGroup ghosts = new GhostsGroup();
	private final Ladybug paprika = new Ladybug();
	private PlayerInputs inputs;

	@BeforeEach
	void setUp() {
		krok.setColor(GhostColor.RED);
		fizz.setColor(GhostColor.PINK);
		ghosts.setGhosts(List.of(krok, fizz));
		ghosts.setAllComputed();
		paprika.setName("Paprika");
		inputs = new PlayerInputs(new LadybugsGroup(List.of(new Ladybug(), paprika)), ghosts);
	}

	@Test
	@DisplayName("en solo, il n'y a pas de fantôme humain à piloter")
	void noHumanGhostInSolo() {
		assertThat(inputs.humanGhost()).isEmpty();
	}

	@Test
	@DisplayName("en 2 joueurs, la boîte est celle du fantôme choisi")
	void theHumanGhostInputIsTheChosenGhostOne() {
		ghosts.setHumanPlayer(fizz);
		assertThat(inputs.humanGhost()).containsSame(fizz.getPlayerInput());
	}

	@Test
	@DisplayName("un fantôme qui devient humain ne garde aucun ordre d'une ancienne partie")
	void aNewHumanGhostStartsWithoutOrders() {
		fizz.getPlayerInput().request(GameMainConstants.POINT_LEFT);
		ghosts.setHumanPlayer(fizz);
		assertThat(fizz.getPlayerInput().hasRequest()).isFalse();
	}

	@Test
	@DisplayName("sans table du salon : flèches et manette 1 pour Ladybug, ZQSD et manette 2 pour le fantôme humain")
	void withoutTableTheDefaultRouting() {
		ghosts.setHumanPlayer(fizz);
		assertThat(inputs.characterOf(InputSource.KEYBOARD_ARROWS)).contains(PlayerInputs.LADYBUG_NAME);
		assertThat(inputs.characterOf(InputSource.XBOX_PAD_1)).contains(PlayerInputs.LADYBUG_NAME);
		assertThat(inputs.characterOf(InputSource.TOUCH)).contains(PlayerInputs.LADYBUG_NAME);
		assertThat(inputs.of(InputSource.KEYBOARD_ZQSD)).containsSame(fizz.getPlayerInput());
		assertThat(inputs.of(InputSource.XBOX_PAD_2)).containsSame(fizz.getPlayerInput());
		assertThat(inputs.of(InputSource.KEYBOARD_IJKL)).isEmpty();
	}

	@Test
	@DisplayName("avec la table du salon, chaque appareil pilote le personnage choisi, les autres rien")
	void theLobbyTableRoutesEachDevice() {
		ghosts.setHumanPlayer(krok);
		ghosts.setHumanPlayer(fizz);
		inputs.assign(java.util.Map.of(InputSource.XBOX_PAD_2, PlayerInputs.LADYBUG_NAME, InputSource.KEYBOARD_IJKL,
		        krok.getName(), InputSource.KEYBOARD_ARROWS, fizz.getName()));
		assertThat(inputs.characterOf(InputSource.XBOX_PAD_2)).contains(PlayerInputs.LADYBUG_NAME);
		assertThat(inputs.of(InputSource.KEYBOARD_IJKL)).containsSame(krok.getPlayerInput());
		assertThat(inputs.of(InputSource.KEYBOARD_ARROWS)).containsSame(fizz.getPlayerInput());
		assertThat(inputs.of(InputSource.XBOX_PAD_1)).as("appareil hors de la table").isEmpty();
		assertThat(inputs.of(InputSource.KEYBOARD_ZQSD)).isEmpty();

		inputs.useDefaultAssignments();
		assertThat(inputs.characterOf(InputSource.KEYBOARD_ARROWS)).contains(PlayerInputs.LADYBUG_NAME);
	}

	@Test
	@DisplayName("chaque Ladybug reçoit les ordres de son appareil")
	void eachLadybugIsReachedByItsDevice() {
		inputs.assign(java.util.Map.of(InputSource.KEYBOARD_IJKL, "Paprika"));

		assertThat(inputs.of(InputSource.KEYBOARD_IJKL)).containsSame(paprika.getPlayerInput());
	}

	@Test
	@DisplayName("un Ladybug qui attend un appareil n'est jamais rendu à l'ordinateur")
	void aWaitingLadybugIsNeverReleased() {
		inputs.assign(java.util.Map.of(InputSource.XBOX_PAD_2, "Paprika"));
		inputs.waitFor("Paprika", InputSource.XBOX_PAD_2, 0);

		assertThat(inputs.releaseExpiredGhost(Long.MAX_VALUE, 0)).isEmpty();
		assertThat(inputs.waiting()).isPresent();
	}

	// --- manette perdue (C57, 20.5.3b)

	private static final java.util.Map<InputSource, String> TABLE = java.util.Map.of(InputSource.XBOX_PAD_1,
	        PlayerInputs.LADYBUG_NAME, InputSource.XBOX_PAD_2, "Krok");

	@Test
	@DisplayName("un appareil libre prend le personnage qui attend ; un appareil déjà pris, non")
	void aFreeDeviceTakesTheWaitingCharacter() {
		inputs.assign(TABLE);
		inputs.waitFor("Krok", InputSource.XBOX_PAD_2, 0);
		assertThat(inputs.resume(InputSource.XBOX_PAD_1)).isFalse(); // pilote déjà Ladybug
		assertThat(inputs.resume(InputSource.XBOX_PAD_3)).isTrue();
		assertThat(inputs.characterOf(InputSource.XBOX_PAD_3)).contains("Krok");
		assertThat(inputs.characterOf(InputSource.XBOX_PAD_2)).isEmpty();
		assertThat(inputs.waiting()).isEmpty();
	}

	@Test
	@DisplayName("la manette perdue, rebranchée, reprend sa place")
	void theLostPadComingBackTakesItsPlaceAgain() {
		inputs.assign(TABLE);
		inputs.waitFor("Krok", InputSource.XBOX_PAD_2, 0);
		assertThat(inputs.resume(InputSource.XBOX_PAD_2)).isTrue();
		assertThat(inputs.characterOf(InputSource.XBOX_PAD_2)).contains("Krok");
	}

	@Test
	@DisplayName("un fantôme qui attend 60 s est rendu à l'ordinateur ; Ladybug attend sans limite")
	void aWaitingGhostIsGivenBackAfterTheLimit() {
		inputs.assign(TABLE);
		inputs.waitFor("Krok", InputSource.XBOX_PAD_2, 1000);
		assertThat(inputs.releaseExpiredGhost(60_999, 60_000)).isEmpty();
		assertThat(inputs.releaseExpiredGhost(61_000, 60_000)).contains("Krok");
		assertThat(inputs.characterOf(InputSource.XBOX_PAD_2)).isEmpty();
		assertThat(inputs.characterOf(InputSource.XBOX_PAD_1)).contains(PlayerInputs.LADYBUG_NAME);

		inputs.waitFor(PlayerInputs.LADYBUG_NAME, InputSource.XBOX_PAD_1, 0);
		assertThat(inputs.releaseExpiredGhost(10_000_000, 60_000)).isEmpty();
		assertThat(inputs.waiting()).isPresent();
	}

	@Test
	@DisplayName("par défaut, les flèches et la manette 1 pilotent Ladybug : l'un a un autre appareil")
	void defaultDevicesShareLadybug() {
		assertThat(inputs.hasOtherDevice(PlayerInputs.LADYBUG_NAME, InputSource.XBOX_PAD_1)).isTrue();
		inputs.assign(TABLE);
		assertThat(inputs.hasOtherDevice(PlayerInputs.LADYBUG_NAME, InputSource.XBOX_PAD_1)).isFalse();
	}
}
