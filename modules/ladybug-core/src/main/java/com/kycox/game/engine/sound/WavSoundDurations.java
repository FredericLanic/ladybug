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
import java.io.IOException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.function.Function;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.kycox.game.constant.sounds.Sounds;

/**
 * Durée des sons, lue dans l'en-tête des fichiers {@code .wav} (étape 3.5.3b).
 *
 * <p>La lecture est écrite en Java simple, sans {@code javax.sound} (étape W2a) :
 * le bureau, le serveur et plus tard Android ont ainsi les mêmes durées, à partir
 * des mêmes fichiers.
 *
 * <p>Un fichier {@code .wav} commence par {@code RIFF}, sa taille et {@code WAVE},
 * puis enchaîne des blocs (nom de 4 lettres, taille, contenu). Le bloc
 * {@code fmt } donne le nombre de mesures par seconde et la taille d'une mesure,
 * le bloc {@code data} la taille du son.
 */
public class WavSoundDurations implements SoundDurations {
	private static final Logger logger = LoggerFactory.getLogger(WavSoundDurations.class);

	/** La façon de trouver le fichier d'un son : celle du jeu cherche dans les ressources, un test en donne une autre. */
	private final Function<Sounds, URL> fileFinder;

	public WavSoundDurations() {
		this(sound -> findIn(WavSoundDurations.class.getClassLoader(), sound));
	}

	WavSoundDurations(Function<Sounds, URL> fileFinder) {
		this.fileFinder = fileFinder;
	}

	/**
	 * Le fichier d'un son dans les ressources. L'application Android n'en garde qu'un exemplaire, dans
	 * son dossier {@code assets}, que son chargeur de classes voit aussi sous ce nom.
	 */
	static URL findIn(ClassLoader loader, Sounds sound) {
		var path = "sound/wav/" + sound.getFileName();
		var url = loader.getResource(path);
		return url != null ? url : loader.getResource("assets/" + path);
	}

	/**
	 * Durée du son en millisecondes ; 0 si le fichier est absent ou illisible.
	 */
	@Override
	public long of(Sounds sound) {
		var url = fileFinder.apply(sound);
		if (url == null) {
			logger.warn("No file for sound {}", sound);
			return 0;
		}
		try (var in = new DataInputStream(new BufferedInputStream(url.openStream()))) {
			return milliseconds(in);
		} catch (IOException e) {
			logger.warn("Cannot read the duration of sound {}: {}", sound, e.toString());
			return 0;
		}
	}

	/** Parcourt les blocs jusqu'à celui du son ; un fichier tronqué lève une {@code IOException}. */
	private static long milliseconds(DataInputStream in) throws IOException {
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
				// même calcul (en float) que javax.sound, pour garder les mêmes durées
				var microseconds = (long) (size / frameSize * 1_000_000L / (float) framesPerSecond);
				return microseconds / 1000;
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
