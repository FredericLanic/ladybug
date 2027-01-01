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

import java.io.IOException;
import java.io.InputStream;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.badlogic.gdx.Audio;
import com.badlogic.gdx.audio.AudioDevice;
import com.badlogic.gdx.utils.GdxRuntimeException;
import com.kycox.game.constant.sounds.Sounds;
import com.kycox.game.engine.sound.WavReader;

/**
 * Les musiques en boucle, envoyées à la sortie audio en un flux continu. Un fil dédié charge les
 * boucles puis écrit dans la sortie, parce que l'écriture bloque tant que son tampon est plein ; lui
 * seul touche à la sortie une fois ouverte. Pendant une pause il cesse d'écrire, et ce qui reste dans
 * le tampon, très court, finit de jouer.
 */
final class StreamedMusic {
	private static final Logger logger = LoggerFactory.getLogger(StreamedMusic.class);
	/** Les échantillons écrits à la fois : environ 23 ms. */
	private static final int CHUNK = 1024;
	private static final long CLOSING_MILLIS = TimeUnit.SECONDS.toMillis(1);

	private final Function<Sounds, InputStream> files;
	private final List<Sounds> musics;
	private final Object lock = new Object();
	/** Tout ce qui suit, jusqu'au fil, est partagé entre les deux fils et protégé par {@link #lock}. */
	private final Map<Sounds, short[]> loops = new EnumMap<>(Sounds.class);
	private final LoopStream stream = new LoopStream();
	private Sounds playing;
	private boolean paused;
	private boolean closed;
	private Thread feeder;

	/** @param files le contenu du fichier {@code .wav} d'une musique */
	StreamedMusic(Audio audio, Function<Sounds, InputStream> files, Collection<Sounds> musics) {
		this.files = files;
		this.musics = List.copyOf(musics);
		try {
			open(audio.newAudioDevice(LoopStream.SAMPLES_PER_SECOND, true));
		} catch (GdxRuntimeException | IllegalArgumentException | IllegalStateException e) {
			// Android laisse passer les erreurs d'AudioTrack telles quelles
			logger.warn("No audio stream for the level music: {}", e.toString());
		}
	}

	/**
	 * Confie la sortie au fil. Sans carte son, libGDX en donne une factice, de latence nulle, qui
	 * n'attend jamais : le fil tournerait à vide, on la rend donc aussitôt.
	 */
	private void open(AudioDevice device) {
		if (device.getLatency() == 0) {
			logger.warn("No audio stream for the level music: no sound card");
			device.dispose();
			return;
		}
		feeder = new Thread(() -> feed(device), "level-music");
		feeder.setDaemon(true);
		feeder.setPriority(Thread.MAX_PRIORITY);
		feeder.start();
	}

	/** @return faux si la boucle n'est pas (encore) chargée ou si la sortie audio manque */
	boolean loop(Sounds music, float fromSeconds) {
		synchronized (lock) {
			var samples = loops.get(music);
			if (samples == null) {
				return false;
			}
			stream.start(samples, fromSeconds);
			playing = music;
			lock.notifyAll();
			return true;
		}
	}

	/** Coupe la boucle si c'est elle qui joue. */
	void stop(Sounds music) {
		synchronized (lock) {
			if (music == playing) {
				stream.stop();
				playing = null;
			}
		}
	}

	/** @return 0 si cette musique ne joue pas */
	float positionSeconds(Sounds music) {
		synchronized (lock) {
			return music == playing ? stream.positionSeconds() : 0;
		}
	}

	void pause() {
		synchronized (lock) {
			paused = true;
		}
	}

	void resume() {
		synchronized (lock) {
			paused = false;
			lock.notifyAll();
		}
	}

	/** Arrête le fil, qui libère la sortie audio, et attend qu'il ait fini. */
	void dispose() {
		synchronized (lock) {
			closed = true;
			lock.notifyAll();
		}
		if (feeder == null) {
			return;
		}
		try {
			feeder.join(CLOSING_MILLIS);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		}
	}

	private void feed(AudioDevice device) {
		try {
			musics.forEach(this::load);
			var chunk = new short[CHUNK];
			while (awaitChunk(chunk)) {
				device.writeSamples(chunk, 0, chunk.length);
			}
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		} catch (GdxRuntimeException | IllegalArgumentException | IllegalStateException e) {
			// comme à l'ouverture : une exception sortie du fil fermerait l'application Android
			logger.warn("The level music stopped: {}", e.toString());
			forgetLoops();
		} finally {
			release(device);
		}
	}

	/** Sur Android, fermer une sortie perdue peut échouer à son tour : rien ne doit sortir du fil. */
	private static void release(AudioDevice device) {
		try {
			device.dispose();
		} catch (GdxRuntimeException | IllegalStateException e) {
			logger.warn("Cannot release the audio stream: {}", e.toString());
		}
	}

	/** Une musique illisible reste muette. */
	private void load(Sounds music) {
		try (var in = files.apply(music)) {
			var samples = WavReader.readSamples(in, LoopStream.SAMPLES_PER_SECOND);
			if (samples.length > 0) {
				synchronized (lock) {
					loops.put(music, samples);
				}
			}
		} catch (IOException | GdxRuntimeException e) {
			logger.warn("Music {} unavailable: {}", music.getFileName(), e.toString());
		}
	}

	/** Attend qu'il y ait quelque chose à jouer ; faux quand tout ferme. */
	private boolean awaitChunk(short[] chunk) throws InterruptedException {
		synchronized (lock) {
			while (!closed && (paused || !stream.fill(chunk))) {
				lock.wait();
			}
			return !closed;
		}
	}

	private void forgetLoops() {
		synchronized (lock) {
			loops.clear();
			stream.stop();
			playing = null;
		}
	}
}
