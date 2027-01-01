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

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

/**
 * Lecture des fichiers {@code .wav} en Java simple, sans {@code javax.sound}.
 *
 * <p>Un fichier {@code .wav} commence par {@code RIFF}, sa taille et {@code WAVE},
 * puis enchaîne des blocs (nom de 4 lettres, taille, contenu). Le bloc
 * {@code fmt } donne le nombre de mesures par seconde et la taille d'une mesure,
 * le bloc {@code data} la taille du son.
 */
public final class WavReader {

	/** Ce que le fichier annonce avant le son ; les tailles sont en octets. */
	public record Header(Format format, long dataSize) {
	}

	/** Le bloc {@code fmt } ; {@code bitsPerSample} vaut 0 quand le fichier ne le dit pas. */
	public record Format(int encoding, int channels, long framesPerSecond, int frameSize, int bitsPerSample) {
		private static final int PCM = 1;

		private boolean isMono16BitPcm() {
			return encoding == PCM && channels == 1 && bitsPerSample == Short.SIZE;
		}
	}

	private WavReader() {
	}

	/**
	 * @return tous les échantillons d'un son mono en 16 bits non compressé
	 * @throws IOException si le fichier est illisible, tronqué, ou dans un autre format ou une autre cadence
	 */
	public static short[] readSamples(InputStream stream, int framesPerSecond) throws IOException {
		var in = new DataInputStream(new BufferedInputStream(stream));
		var header = readHeader(in);
		if (!header.format().isMono16BitPcm() || header.format().framesPerSecond() != framesPerSecond) {
			throw new IOException("only " + framesPerSecond + " Hz 16-bit mono PCM is supported: " + header.format());
		}
		var bytes = in.readNBytes((int) Math.min(header.dataSize(), Integer.MAX_VALUE));
		if (bytes.length < header.dataSize()) {
			throw new EOFException("sound data cut short");
		}
		var samples = new short[bytes.length / Short.BYTES];
		ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(samples);
		return samples;
	}

	/**
	 * Parcourt les blocs jusqu'à celui du son, et s'arrête au début de celui-ci.
	 *
	 * @throws IOException si le fichier n'est pas un {@code .wav}, est tronqué ou sans format utilisable
	 */
	public static Header readHeader(DataInputStream in) throws IOException {
		expectName(in, "RIFF");
		readNumber(in); // taille du fichier
		expectName(in, "WAVE");
		Format format = null;
		while (true) {
			var name = readName(in);
			var size = readNumber(in);
			var padding = size % 2; // un bloc occupe toujours un nombre pair d'octets
			if ("data".equals(name)) {
				if (format == null || format.framesPerSecond() == 0 || format.frameSize() == 0) {
					throw new IOException("no usable format before the data");
				}
				return new Header(format, size);
			}
			if ("fmt ".equals(name)) {
				format = readFormat(in, size);
				in.skipNBytes(padding);
			} else {
				in.skipNBytes(size + padding);
			}
		}
	}

	private static Format readFormat(DataInputStream in, long size) throws IOException {
		var encoding = readShortNumber(in);
		var channels = readShortNumber(in);
		var framesPerSecond = readNumber(in);
		in.skipNBytes(4); // octets par seconde
		var frameSize = readShortNumber(in);
		var bitsPerSample = size >= 16 ? readShortNumber(in) : 0;
		in.skipNBytes(size - (size >= 16 ? 16 : 14));
		return new Format(encoding, channels, framesPerSecond, frameSize, bitsPerSample);
	}

	private static void expectName(DataInputStream in, String expected) throws IOException {
		if (!expected.equals(readName(in))) {
			throw new IOException("not a WAV file: " + expected + " expected");
		}
	}

	private static String readName(DataInputStream in) throws IOException {
		return new String(in.readNBytes(4), StandardCharsets.US_ASCII);
	}

	/** Un nombre sur 4 octets, poids faible en premier comme dans tout fichier {@code .wav}. */
	private static long readNumber(DataInputStream in) throws IOException {
		return Integer.toUnsignedLong(Integer.reverseBytes(in.readInt()));
	}

	private static int readShortNumber(DataInputStream in) throws IOException {
		return Short.toUnsignedInt(Short.reverseBytes(in.readShort()));
	}
}
