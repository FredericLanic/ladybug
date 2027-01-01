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

import java.io.DataInputStream;
import java.io.IOException;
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
	public record Header(long framesPerSecond, int frameSize, long dataSize) {
	}

	private WavReader() {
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
		var framesPerSecond = 0L;
		var frameSize = 0;
		while (true) {
			var name = readName(in);
			var size = readNumber(in);
			var padding = size % 2; // un bloc occupe toujours un nombre pair d'octets
			if ("data".equals(name)) {
				if (framesPerSecond == 0 || frameSize == 0) {
					throw new IOException("no usable format before the data");
				}
				return new Header(framesPerSecond, frameSize, size);
			}
			if ("fmt ".equals(name)) {
				in.skipNBytes(4); // codage et nombre de voies
				framesPerSecond = readNumber(in);
				in.skipNBytes(4); // octets par seconde
				frameSize = Short.toUnsignedInt(Short.reverseBytes(in.readShort()));
				in.skipNBytes(size - 14 + padding);
			} else {
				in.skipNBytes(size + padding);
			}
		}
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
}
