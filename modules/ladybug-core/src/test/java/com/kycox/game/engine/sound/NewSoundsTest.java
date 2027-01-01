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
package com.kycox.game.engine.sound;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.function.BiConsumer;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import com.kycox.game.constant.sounds.LevelMusic;
import com.kycox.game.constant.sounds.Sounds;

/** Les sons demandés pendant un battement : chaque événement demande son son, et lui seul. */
class NewSoundsTest {
	private final NewSounds newSounds = new NewSounds();

	private static Arguments request(String name, BiConsumer<NewSounds, Boolean> method, Sounds expected) {
		return Arguments.of(name, method, expected);
	}

	static Stream<Arguments> requests() {
		return Stream.of(request("fantôme mangé", NewSounds::addDyingGhost, Sounds.GHOST_EATEN),
		        request("début de niveau", NewSounds::addGameBeginLevel, Sounds.GAME_BEGIN_LEVEL),
		        request("entracte", NewSounds::addIntermission, Sounds.LADYBUG_INTERMISSION),
		        request("musique du menu", NewSounds::addMenuMusic, Sounds.MENU_MUSIC),
		        request("gomme mangée", NewSounds::addLadybugEatenAPoint, Sounds.LADYBUG_CHOMP),
		        request("Ladybug mange un fantôme", NewSounds::addLadybugEatGhost, Sounds.LADYBUG_EAT_GHOST),
		        request("fruit mangé", NewSounds::addLaybugEatenFruit, Sounds.LADYBUG_EAT_FRUIT),
		        request("vie en plus", NewSounds::addNewLife, Sounds.LADYBUG_EXTRA_PAC),
		        request("fantôme régénéré", NewSounds::addRegeneratedGhost, Sounds.GHOST_REGENERATE),
		        request("fantôme effrayé", NewSounds::addScaredGhost, Sounds.GHOST_SCARED),
		        request("téléportation", NewSounds::addTeleport, Sounds.COMMON_TELEPORT));
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("requests")
	@DisplayName("chaque événement demande son son seulement quand il se produit")
	void eachEventRequestsItsOwnSound(String name, BiConsumer<NewSounds, Boolean> method, Sounds expected) {
		method.accept(newSounds, false);
		assertThat(newSounds.getSounds()).isEmpty();

		method.accept(newSounds, true);
		assertThat(newSounds.getSounds()).containsExactly(expected);
		assertThat(newSounds.hasSound(expected)).isTrue();
	}

	@ParameterizedTest(name = "{0} % de gommes mangées : {1}")
	@CsvSource({ "0, SKY_BLUE_STREET_1", "39, SKY_BLUE_STREET_1", "40, SKY_BLUE_STREET_2", "59, SKY_BLUE_STREET_2",
	        "60, SKY_BLUE_STREET_3", "79, SKY_BLUE_STREET_3", "80, SKY_BLUE_STREET_4", "100, SKY_BLUE_STREET_4" })
	@DisplayName("la musique accélère avec le pourcentage de gommes mangées")
	void theLevelMusicFollowsTheEatenPercentage(int percent, Sounds expected) {
		newSounds.addLevelMusic(true, LevelMusic.SKY_BLUE_STREET, percent);

		assertThat(newSounds.getSounds()).containsExactly(expected);
	}

	@ParameterizedTest
	@CsvSource({ "0", "40", "60", "80" })
	@DisplayName("sans demande, pas de musique de niveau")
	void noLevelMusicWhenNotRequested(int percent) {
		newSounds.addLevelMusic(false, LevelMusic.SKY_BLUE_STREET, percent);

		assertThat(newSounds.getSounds()).isEmpty();
	}

	@ParameterizedTest(name = "agonie {0}, son à démarrer {1} : {2}")
	@CsvSource({ "true, true, true", "true, false, false", "false, true, false", "false, false, false" })
	@DisplayName("le son de l'agonie n'est demandé que si Ladybug meurt et que l'agonie n'a pas commencé")
	void theDyingSoundNeedsBothConditions(boolean dying, boolean start, boolean expected) {
		newSounds.addLadybugIsDying(dying, start);

		assertThat(newSounds.hasSound(Sounds.LADYBUG_IS_DYING)).isEqualTo(expected);
	}

	@Test
	@DisplayName("initSounds oublie les sons du battement précédent")
	void initSoundsForgetsThePreviousBeat() {
		newSounds.addNewLife(true);

		newSounds.initSounds();

		assertThat(newSounds.getSounds()).isEmpty();
		assertThat(newSounds.hasSound(Sounds.LADYBUG_EXTRA_PAC)).isFalse();
	}
}
