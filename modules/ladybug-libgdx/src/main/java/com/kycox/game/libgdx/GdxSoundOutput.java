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
package com.kycox.game.libgdx;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.badlogic.gdx.Audio;
import com.badlogic.gdx.Files;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.GdxRuntimeException;
import com.kycox.game.constant.sounds.LevelMusic;
import com.kycox.game.constant.sounds.Sounds;
import com.kycox.game.libgdx.scene.SoundOutput;

/**
 * Les sons joués par libGDX, tous chargés à la création. Les musiques, longues, sont lues au fil de
 * l'eau ({@link Music}) ; les effets sont gardés en mémoire ({@link Sound}).
 */
final class GdxSoundOutput implements SoundOutput {
	private static final Logger logger = LoggerFactory.getLogger(GdxSoundOutput.class);
	private static final Set<Sounds> MUSICS = musics();
	/** Ce que rend {@link Sound#play()} quand le son n'est pas parti. */
	private static final long NOT_PLAYED = -1;

	private final Map<Sounds, Sound> effects = new EnumMap<>(Sounds.class);
	private final Map<Sounds, Music> musics = new EnumMap<>(Sounds.class);
	private final List<Music> pausedMusics = new ArrayList<>();

	GdxSoundOutput(Audio audio, Files files) {
		for (var sound : Sounds.values()) {
			// « internal » : les assets sur Android, le classpath sur PC
			var file = files.internal("sound/wav/" + sound.getFileName());
			if (MUSICS.contains(sound)) {
				load(musics, sound, file, audio::newMusic);
			} else {
				load(effects, sound, file, audio::newSound);
			}
		}
	}

	@Override
	public boolean play(Sounds sound) {
		var music = musics.get(sound);
		if (music != null) {
			music.play();
			return true;
		}
		var effect = effects.get(sound);
		return effect != null && effect.play() != NOT_PLAYED;
	}

	@Override
	public void stop(Sounds sound) {
		var music = musics.get(sound);
		if (music != null) {
			music.stop();
			pausedMusics.remove(music);
		}
		var effect = effects.get(sound);
		if (effect != null) {
			effect.stop();
		}
	}

	@Override
	public boolean loop(Sounds sound, float fromSeconds) {
		var music = musics.get(sound);
		if (music == null) {
			return false;
		}
		music.setLooping(true);
		music.play();
		// la position ne se règle qu'une fois la musique lancée (Android)
		music.setPosition(fromSeconds);
		return true;
	}

	@Override
	public float positionSeconds(Sounds sound) {
		var music = musics.get(sound);
		return music == null ? 0 : music.getPosition();
	}

	@Override
	public void setVolume(Sounds sound, float volume) {
		var music = musics.get(sound);
		if (music != null) {
			music.setVolume(volume);
		}
	}

	@Override
	public void pause() {
		musics.values().stream().filter(Music::isPlaying).forEach(pausedMusics::add);
		pausedMusics.forEach(Music::pause);
		effects.values().forEach(Sound::pause);
	}

	@Override
	public void resume() {
		pausedMusics.forEach(Music::play);
		pausedMusics.clear();
		effects.values().forEach(Sound::resume);
	}

	@Override
	public void dispose() {
		musics.values().forEach(Music::dispose);
		effects.values().forEach(Sound::dispose);
	}

	private static Set<Sounds> musics() {
		var musics = EnumSet.of(Sounds.MENU_MUSIC, Sounds.GAME_BEGIN_LEVEL, Sounds.LADYBUG_INTERMISSION);
		Arrays.stream(LevelMusic.values()).forEach(music -> musics.addAll(music.tiers()));
		return musics;
	}

	/** Un son illisible laisse le jeu muet pour lui seul. */
	private static <T> void load(Map<Sounds, T> loaded, Sounds sound, FileHandle file, Function<FileHandle, T> loader) {
		try {
			loaded.put(sound, loader.apply(file));
		} catch (GdxRuntimeException e) {
			logger.warn("Sound {} unavailable: {}", sound.getFileName(), e.toString());
		}
	}
}
