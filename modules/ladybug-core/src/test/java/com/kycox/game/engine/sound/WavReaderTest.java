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
import static org.assertj.core.api.Assertions.assertThatIOException;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.constant.sounds.LevelMusic;

class WavReaderTest {
	private static final int RATE = 44_100;
	private static final int PCM = 1;

	@Test
	@DisplayName("les échantillons sont lus dans l'ordre, poids faible en premier")
	void theSamplesAreRead() throws IOException {
		var wav = wav(PCM, 1, RATE, 16, 6, 1, -2, 300);

		assertThat(read(wav)).containsExactly((short) 1, (short) -2, (short) 300);
	}

	@Test
	@DisplayName("toutes les boucles du jeu sont au format que le flux sait jouer")
	void everyLevelMusicIsReadable() throws IOException {
		for (var music : LevelMusic.values()) {
			for (var tier : music.tiers()) {
				var url = WavSoundDurations.findIn(WavReader.class.getClassLoader(), tier);
				try (var in = url.openStream()) {
					assertThat(WavReader.readSamples(in, RATE)).as(tier.name()).isNotEmpty();
				}
			}
		}
	}

	@Test
	void aCompressedSoundIsRefused() {
		assertThatIOException().isThrownBy(() -> read(wav(85, 1, RATE, 16, 2, 1)));
	}

	@Test
	void aStereoSoundIsRefused() {
		assertThatIOException().isThrownBy(() -> read(wav(PCM, 2, RATE, 16, 2, 1)));
	}

	@Test
	void an8BitSoundIsRefused() {
		assertThatIOException().isThrownBy(() -> read(wav(PCM, 1, RATE, 8, 2, 1)));
	}

	@Test
	void anotherSampleRateIsRefused() {
		assertThatIOException().isThrownBy(() -> read(wav(PCM, 1, 22_050, 16, 2, 1)));
	}

	@Test
	void aSoundCutShortIsRefused() {
		assertThatIOException().isThrownBy(() -> read(wav(PCM, 1, RATE, 16, 8, 1)));
	}

	@Test
	@DisplayName("un format sans taille d'échantillon ne donne pas de son")
	void aShortFormatIsRefused() {
		var content = ByteBuffer.allocate(46).order(ByteOrder.LITTLE_ENDIAN);
		content.put(name("RIFF")).putInt(0).put(name("WAVE"));
		content.put(name("fmt ")).putInt(14).putShort((short) PCM).putShort((short) 1).putInt(RATE).putInt(RATE * 2)
		        .putShort((short) 2);
		content.put(name("data")).putInt(2).putShort((short) 1);

		assertThatIOException().isThrownBy(() -> read(content.array()));
	}

	private static short[] read(byte[] content) throws IOException {
		return WavReader.readSamples(new ByteArrayInputStream(content), RATE);
	}

	/** @param dataSize la taille annoncée du son, en octets */
	private static byte[] wav(int encoding, int channels, int rate, int bits, int dataSize, int... samples) {
		var content = ByteBuffer.allocate(44 + samples.length * 2).order(ByteOrder.LITTLE_ENDIAN);
		content.put(name("RIFF")).putInt(0).put(name("WAVE"));
		content.put(name("fmt ")).putInt(16).putShort((short) encoding).putShort((short) channels).putInt(rate)
		        .putInt(rate * 2).putShort((short) 2).putShort((short) bits);
		content.put(name("data")).putInt(dataSize);
		for (var sample : samples) {
			content.putShort((short) sample);
		}
		return content.array();
	}

	private static byte[] name(String name) {
		return name.getBytes(StandardCharsets.US_ASCII);
	}
}
