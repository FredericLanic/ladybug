package com.kycox.game.constant.level.file;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Trouve, lit et contrôle un niveau (étape 7.2).
 *
 * <p>Même priorité que pour les autres fichiers de réglage du jeu
 * ({@code ConfigLocations}) : le dossier à côté du jar d'abord, puis le
 * classpath, donc le jar. Pour le niveau {@code level-3} :
 * <ol>
 * <li>{@code <dossier courant>/levels/level-3.txt} ;</li>
 * <li>{@code classpath:/levels/level-3.txt}.</li>
 * </ol>
 * Un niveau déposé à côté du jar remplace donc celui du jar, sans recompiler.
 *
 * <p>Le niveau renvoyé est toujours <b>jouable</b> : il a passé
 * {@link LevelParser} puis {@link LevelValidator}. Sinon une
 * {@link LevelFormatException} le dit en français.
 */
public final class LevelLoader {
	/** Dossier des niveaux, à côté du jar et dans le classpath. */
	public static final String LEVELS_DIRECTORY = "levels";
	/** Extension des fichiers de niveau. */
	public static final String EXTENSION = ".txt";
	/** Début du nom des niveaux du jeu : {@code level-1}, {@code level-2}, etc. */
	public static final String LEVEL_PREFIX = "level-";

	private final Path workingDirectory;

	/**
	 * @param workingDirectory le dossier où chercher {@code levels/} avant le
	 *                         classpath (en jeu : le dossier courant)
	 */
	public LevelLoader(Path workingDirectory) {
		this.workingDirectory = workingDirectory;
	}

	/**
	 * Charge un niveau.
	 *
	 * @param name nom du niveau, sans dossier ni extension (par exemple {@code level-3})
	 * @throws LevelFormatException si le niveau est introuvable, mal écrit ou injouable
	 */
	public LevelFile load(String name) {
		var level = LevelParser.parse(name + EXTENSION, readText(name));
		var errors = LevelValidator.validate(level);
		if (!errors.isEmpty()) {
			throw new LevelFormatException(name, "le niveau n'est pas jouable :\n- " + String.join("\n- ", errors));
		}
		return level;
	}

	/**
	 * Charge tous les niveaux du jeu, {@code level-1}, {@code level-2}, etc.,
	 * <b>jusqu'au premier numéro absent</b>. Déposer un {@code level-9.txt} dans
	 * le dossier {@code levels/} à côté du jar ajoute donc un niveau, sans
	 * recompiler. L'ordre des numéros est l'ordre des niveaux dans le jeu.
	 *
	 * @throws LevelFormatException si {@code level-1} est introuvable, ou si un des
	 *                              fichiers est mal écrit ou injouable
	 */
	public List<LevelFile> loadAll() {
		var levels = new ArrayList<LevelFile>();
		for (var number = 1; exists(LEVEL_PREFIX + number); number++) {
			levels.add(load(LEVEL_PREFIX + number));
		}
		if (levels.isEmpty()) {
			throw new LevelFormatException(LEVEL_PREFIX + 1, "aucun niveau trouvé : " + LEVEL_PREFIX + "1" + EXTENSION
			        + " est introuvable (cherché dans " + workingDirectory.resolve(LEVELS_DIRECTORY).toAbsolutePath()
			        + " puis dans le classpath)");
		}
		return levels;
	}

	/** Vrai si un fichier de ce niveau existe dans le dossier courant ou dans le classpath. */
	public boolean exists(String name) {
		var fileName = name + EXTENSION;
		return Files.isRegularFile(workingDirectory.resolve(LEVELS_DIRECTORY).resolve(fileName))
		        || LevelLoader.class.getResource("/" + LEVELS_DIRECTORY + "/" + fileName) != null;
	}

	private String readText(String name) {
		var fileName = name + EXTENSION;
		var external = workingDirectory.resolve(LEVELS_DIRECTORY).resolve(fileName);
		try {
			if (Files.isRegularFile(external)) {
				return Files.readString(external, StandardCharsets.UTF_8);
			}
			try (var in = LevelLoader.class.getResourceAsStream("/" + LEVELS_DIRECTORY + "/" + fileName)) {
				if (in == null) {
					throw new LevelFormatException(name, "introuvable (cherché dans " + external.toAbsolutePath()
					        + " puis dans le classpath, à /" + LEVELS_DIRECTORY + "/" + fileName + ")");
				}
				return new String(in.readAllBytes(), StandardCharsets.UTF_8);
			}
		} catch (IOException e) {
			throw new UncheckedIOException("Lecture impossible du niveau " + name, e);
		}
	}
}
