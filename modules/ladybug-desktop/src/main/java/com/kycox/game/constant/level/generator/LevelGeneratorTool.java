package com.kycox.game.constant.level.generator;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import com.kycox.game.constant.level.file.LevelWriter;

/**
 * Outil en ligne de commande (étape 7F-1) : génère un niveau et l'écrit dans un
 * fichier texte du format de 7A, par défaut {@code levels/generated-<graine>.txt}.
 *
 * <p>Usage : {@code LevelGeneratorTool <graine> [largeur] [dossier]}. La largeur vaut
 * 15, 17, 19 ou 21 (15 par défaut) ; le dossier {@code levels} par défaut. Des portes et des cachettes
 * s'ajoutent avec {@code -Dladybug.generator.secretDoors=N -Dladybug.generator.hiddenPockets=N}.
 *
 * <p>Le jeu ne charge que {@code level-1}, {@code level-2}, etc. : un fichier
 * {@code generated-N.txt} n'entre donc pas dans la partie tant qu'on ne l'a pas
 * renommé en {@code level-N.txt} (numéro suivant le dernier niveau).
 */
public final class LevelGeneratorTool {
	private LevelGeneratorTool() {
	}

	/**
	 * Génère le niveau d'une graine et l'écrit dans le dossier.
	 *
	 * @return le fichier écrit
	 */
	public static Path write(long seed, GeneratorSettings settings, Path directory) throws IOException {
		var level = LevelGenerator.generate(seed, settings);
		Files.createDirectories(directory);
		var file = directory.resolve("generated-" + seed + ".txt");
		Files.writeString(file, LevelWriter.toText(level), StandardCharsets.UTF_8);
		return file;
	}

	public static void main(String[] args) throws IOException {
		var code = run(args, System.out, System.err);
		if (code != 0) {
			System.exit(code);
		}
	}

	/**
	 * Le travail de {@link #main} sans arrêter le programme, pour les tests.
	 *
	 * @return 0 si le niveau est écrit, 1 si les arguments sont faux (l'usage est alors affiché)
	 */
	static int run(String[] args, PrintStream out, PrintStream err) throws IOException {
		if (args.length < 1 || args.length > 3) {
			err.println("Usage : LevelGeneratorTool <graine> [largeur] [dossier]");
			return 1;
		}
		var settings = GeneratorSettings.fromSystemProperties();
		if (args.length >= 2) {
			settings = settings.withWidth(Integer.parseInt(args[1]));
		}
		var directory = Path.of(args.length == 3 ? args[2] : "levels");
		out.println("Écrit : " + write(Long.parseLong(args[0]), settings, directory));
		return 0;
	}
}
