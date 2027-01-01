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

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.kycox.game.constant.sounds.Sounds;

/**
 * Durées des sons lues dans les fichiers, sans carte son (étapes 3.5.3b et W2a).
 */
class WavSoundDurationsTest {
	private final WavSoundDurations soundDurations = new WavSoundDurations();

	@TempDir
	private Path folder;

	@Test
	void levelStartMusicLastsFourSeconds() {
		assertThat(soundDurations.of(Sounds.GAME_BEGIN_LEVEL)).isEqualTo(4216);
	}

	@Test
	void everySoundHasADuration() {
		for (var sound : Sounds.values()) {
			assertThat(soundDurations.of(sound)).as(sound.name()).isPositive();
		}
	}

	@Test
	void unknownBlocksAndOddSizesAreSkipped() {
		// 1 000 mesures par seconde, 2 octets par mesure, 3 000 octets de son : 1,5 s
		var wav = wav(block("LIST", 3, new byte[4]), format(1000, 2), block("data", 3000, new byte[0]));

		assertThat(durationOf(wav)).isEqualTo(1500);
	}

	@Test
	void missingFileLastsZero() {
		var withoutFiles = new WavSoundDurations(sound -> null);

		assertThat(withoutFiles.of(Sounds.GAME_BEGIN_LEVEL)).isZero();
	}

	@Test
	void unreachableFileLastsZero() {
		var absent = new WavSoundDurations(sound -> url(folder.resolve("absent.wav")));

		assertThat(absent.of(Sounds.GAME_BEGIN_LEVEL)).isZero();
	}

	@Test
	void anotherKindOfFileLastsZero() {
		assertThat(durationOf("not a sound".getBytes(StandardCharsets.US_ASCII))).isZero();
	}

	@Test
	void truncatedFileLastsZero() {
		assertThat(durationOf(wav(format(1000, 2)))).isZero();
	}

	@Test
	void soundWithoutFormatLastsZero() {
		assertThat(durationOf(wav(block("data", 3000, new byte[0])))).isZero();
	}

	@Test
	void soundWithEmptyFramesLastsZero() {
		assertThat(durationOf(wav(format(1000, 0), block("data", 3000, new byte[0])))).isZero();
	}

	private long durationOf(byte[] content) {
		try {
			var file = Files.write(folder.resolve("sound.wav"), content);
			return new WavSoundDurations(sound -> url(file)).of(Sounds.GAME_BEGIN_LEVEL);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static URL url(Path file) {
		try {
			return file.toUri().toURL();
		} catch (MalformedURLException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static byte[] wav(byte[]... blocks) {
		var buffer = ByteBuffer.allocate(1024).order(ByteOrder.LITTLE_ENDIAN);
		buffer.put("RIFF".getBytes(StandardCharsets.US_ASCII)).putInt(0);
		buffer.put("WAVE".getBytes(StandardCharsets.US_ASCII));
		for (var block : blocks) {
			buffer.put(block);
		}
		var content = new byte[buffer.position()];
		buffer.flip().get(content);
		return content;
	}

	private static byte[] block(String name, int size, byte[] content) {
		return ByteBuffer.allocate(8 + content.length).order(ByteOrder.LITTLE_ENDIAN)
		        .put(name.getBytes(StandardCharsets.US_ASCII)).putInt(size).put(content).array();
	}

	private static byte[] format(int framesPerSecond, int frameSize) {
		var content = ByteBuffer.allocate(16).order(ByteOrder.LITTLE_ENDIAN).putShort((short) 1).putShort((short) 1)
		        .putInt(framesPerSecond).putInt(framesPerSecond * frameSize).putShort((short) frameSize)
		        .putShort((short) 16).array();
		return block("fmt ", 16, content);
	}

	@Test
	@DisplayName("un son rangé seulement dans les assets d'Android est trouvé quand même")
	void aSoundKeptInTheAssetsIsFound(@TempDir Path directory) throws IOException {
		var assets = Files.createDirectories(directory.resolve("assets/sound/wav"));
		Files.createFile(assets.resolve(Sounds.LADYBUG_CHOMP.getFileName()));

		try (var loader = new URLClassLoader(new URL[] { directory.toUri().toURL() }, null)) {
			assertThat(WavSoundDurations.findIn(loader, Sounds.LADYBUG_CHOMP)).isNotNull();
			assertThat(WavSoundDurations.findIn(loader, Sounds.GHOST_EATEN)).isNull();
		}
	}
}
