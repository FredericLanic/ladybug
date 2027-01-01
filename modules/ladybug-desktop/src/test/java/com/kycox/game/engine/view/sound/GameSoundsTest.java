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
package com.kycox.game.engine.view.sound;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import javax.sound.sampled.Clip;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.constant.level.LevelRendering;
import com.kycox.game.constant.sounds.LevelMusic;
import com.kycox.game.constant.sounds.Sounds;
import com.kycox.game.engine.event.EventGameModel;
import com.kycox.game.preferences.LocalPreferences;
import com.kycox.game.snapshot.GameSnapshot;
import com.kycox.game.testutil.Snapshots;

/**
 * Ce que le poste joue à chaque battement : les sons demandés par la photo de la partie, sans
 * vraie carte son (les clips sont de faux clips).
 */
class GameSoundsTest {
	private final LocalPreferences preferences = new LocalPreferences();
	private final SoundClips soundClips = mock(SoundClips.class);
	private final GameSounds gameSounds = new GameSounds(preferences, soundClips);

	private static EventGameModel eventWith(Sounds... sounds) {
		var base = Snapshots.inGame(Snapshots.ladybug(false, false), List.of());
		var snapshot = new GameSnapshot(base.status(), base.numLevel(), base.score(), base.nbrPlayers(), base.ladybugs().getFirst(),
		        base.ghosts(), base.maze(), false, LevelRendering.LINES_RENDERING, base.scoreMessages(),
		        List.of(sounds));
		return new EventGameModel(new Object(), snapshot);
	}

	@Test
	@DisplayName("les sons demandés par la photo sont joués")
	void requestedSoundsArePlayed() {
		var clip = mock(Clip.class);
		when(soundClips.clipOf(Sounds.LADYBUG_CHOMP)).thenReturn(clip);

		gameSounds.onApplicationEvent(eventWith(Sounds.LADYBUG_CHOMP));

		verify(clip, timeout(2_000)).start();
		verify(soundClips, never()).clipOf(Sounds.GHOST_EATEN);
	}

	@Test
	@DisplayName("sans sortie audio (clip absent), le jeu reste muet sans planter")
	void missingClipIsIgnored() {
		when(soundClips.clipOf(any())).thenReturn(null);

		gameSounds.onApplicationEvent(eventWith(Sounds.GHOST_EATEN));

		verify(soundClips).clipOf(Sounds.GHOST_EATEN);
	}

	@Test
	@DisplayName("quand Ladybug meurt, tous les sons sont coupés")
	void dyingStopsEverySound() {
		gameSounds.onApplicationEvent(eventWith(Sounds.LADYBUG_IS_DYING));

		for (var sound : Sounds.values()) {
			verify(soundClips, times(LevelMusic.of(sound).isPresent() ? 0 : 1)).stop(sound);
		}
	}

	@Test
	@DisplayName("le jingle de début de niveau coupe tous les sons sauf lui")
	void beginLevelStopsTheOthers() {
		gameSounds.onApplicationEvent(eventWith(Sounds.GAME_BEGIN_LEVEL));

		verify(soundClips).stop(Sounds.GHOST_EATEN);
		verify(soundClips, never()).stop(Sounds.GAME_BEGIN_LEVEL);
	}

	@Test
	@DisplayName("la musique d'entracte coupe tous les sons sauf elle")
	void intermissionStopsTheOthers() {
		gameSounds.onApplicationEvent(eventWith(Sounds.LADYBUG_INTERMISSION));

		verify(soundClips).stop(Sounds.GHOST_EATEN);
		verify(soundClips, never()).stop(Sounds.LADYBUG_INTERMISSION);
	}

	@Test
	@DisplayName("son coupé sur ce poste : rien n'est joué et tout est arrêté")
	void soundOffStopsEverything() {
		preferences.toggleSound();

		gameSounds.onApplicationEvent(eventWith(Sounds.LADYBUG_CHOMP));

		verify(soundClips, never()).clipOf(any());
		verify(soundClips).stop(Sounds.LADYBUG_CHOMP);
	}

	@Test
	@DisplayName("la musique du niveau tourne en boucle, puis se coupe avec le son du poste")
	void levelMusicLoopsUntilSoundIsOff() {
		var clip = mock(Clip.class);
		when(clip.getFrameLength()).thenReturn(1_000);
		when(soundClips.clipOf(Sounds.PURE_RACEWAY_1)).thenReturn(clip);

		gameSounds.onApplicationEvent(eventWith(Sounds.PURE_RACEWAY_1));
		preferences.toggleSound();
		gameSounds.onApplicationEvent(eventWith(Sounds.PURE_RACEWAY_1));

		verify(clip).loop(Clip.LOOP_CONTINUOUSLY);
		verify(soundClips).stop(Sounds.PURE_RACEWAY_1);
	}

	@Test
	@DisplayName("au démarrage, tous les sons sont préchargés")
	void preloadsEverySound() {
		when(soundClips.preloadAll()).thenReturn(16L);

		gameSounds.preloadSounds();

		verify(soundClips).preloadAll();
	}
}
