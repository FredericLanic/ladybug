package com.kycox.game.constant.level.generator;

import java.util.List;

/**
 * Réglages du {@link LevelGenerator} (étape 7F-1).
 *
 * @param width            largeur du labyrinthe en cases : 15, 17, 19 ou 21
 *                         (toujours impaire, pour que l'axe de symétrie tombe sur une colonne)
 * @param maxDeadEnds      nombre maximal de culs-de-sac ; chaque niveau en tire un nombre au hasard entre 0 et ce maximum
 * @param maxBlockedPairs  nombre maximal de paires de carrefours bouchés (les gros blocs de mur)
 * @param loopDensity      probabilité (de 0 à 1) d'ajouter une boucle sur chaque couloir qui n'est pas dans l'arbre
 * @param teleportPairs    nombre de paires de téléporteurs sur les bords gauche et droit
 * @param randomMegaGums   nombre de méga-gommes tirées au hasard à chaque partie (ligne {@code megagums} du fichier)
 * @param secretDoors      nombre de raccourcis secrets : chaque tirage ferme un couloir par une porte, et son
 *                         symétrique (donc 1 ou 2 portes par tirage) ; 0 par défaut, le niveau est alors celui d'avant
 * @param hiddenPockets    nombre de cachettes : chaque tirage creuse une case cachée au centre d'un bloc de mur, avec
 *                         une porte et une gomme cachée, et sa symétrique ; 0 par défaut
 */
public record GeneratorSettings(int width, int maxDeadEnds, int maxBlockedPairs, double loopDensity,
        int teleportPairs, int randomMegaGums, int secretDoors, int hiddenPockets) {
	/** Hauteur fixe du labyrinthe, en cases. */
	public static final int HEIGHT = 15;
	/** Largeurs possibles. */
	public static final List<Integer> WIDTHS = List.of(15, 17, 19, 21);

	public GeneratorSettings {
		if (!WIDTHS.contains(width)) {
			throw new IllegalArgumentException("Largeur " + width + " impossible, choisir parmi " + WIDTHS);
		}
		if (maxDeadEnds < 0 || maxBlockedPairs < 0 || teleportPairs < 0 || randomMegaGums < 0 || secretDoors < 0
		        || hiddenPockets < 0) {
			throw new IllegalArgumentException("Les réglages ne peuvent pas être négatifs");
		}
		if (loopDensity < 0 || loopDensity > 1) {
			throw new IllegalArgumentException("La densité de boucles doit être entre 0 et 1 : " + loopDensity);
		}
	}

	/** Réglages avec des raccourcis secrets, sans cachette. */
	public GeneratorSettings(int width, int maxDeadEnds, int maxBlockedPairs, double loopDensity, int teleportPairs,
	        int randomMegaGums, int secretDoors) {
		this(width, maxDeadEnds, maxBlockedPairs, loopDensity, teleportPairs, randomMegaGums, secretDoors, 0);
	}

	/** Réglages sans porte (comme avant 7 bis). */
	public GeneratorSettings(int width, int maxDeadEnds, int maxBlockedPairs, double loopDensity, int teleportPairs,
	        int randomMegaGums) {
		this(width, maxDeadEnds, maxBlockedPairs, loopDensity, teleportPairs, randomMegaGums, 0, 0);
	}

	/** Les réglages par défaut : 15 × 15, jusqu'à 4 culs-de-sac, 3 paires de blocs, 1 téléporteur. */
	public static GeneratorSettings defaults() {
		return new GeneratorSettings(15, 4, 3, 0.15, 1, 4, 0, 0);
	}

	/** Propriété système du nombre de raccourcis secrets : {@code -Dladybug.generator.secretDoors=2}. */
	public static final String SECRET_DOORS_PROPERTY = "ladybug.generator.secretDoors";
	/** Propriété système du nombre de cachettes : {@code -Dladybug.generator.hiddenPockets=2}. */
	public static final String HIDDEN_POCKETS_PROPERTY = "ladybug.generator.hiddenPockets";

	/**
	 * Les réglages par défaut, avec le nombre de portes et de cachettes demandé par les propriétés système
	 * (0 si elles sont absentes ou illisibles : le jeu reste alors celui d'avant 7 bis).
	 */
	public static GeneratorSettings fromSystemProperties() {
		return defaults().withSecretDoors(Math.max(0, Integer.getInteger(SECRET_DOORS_PROPERTY, 0)))
		        .withHiddenPockets(Math.max(0, Integer.getInteger(HIDDEN_POCKETS_PROPERTY, 0)));
	}

	/** Les mêmes réglages avec une autre largeur. */
	public GeneratorSettings withWidth(int newWidth) {
		return new GeneratorSettings(newWidth, maxDeadEnds, maxBlockedPairs, loopDensity, teleportPairs,
		        randomMegaGums, secretDoors, hiddenPockets);
	}

	/** Les mêmes réglages avec ce nombre de raccourcis secrets. */
	public GeneratorSettings withSecretDoors(int count) {
		return new GeneratorSettings(width, maxDeadEnds, maxBlockedPairs, loopDensity, teleportPairs, randomMegaGums,
		        count, hiddenPockets);
	}

	/** Les mêmes réglages avec ce nombre de cachettes. */
	public GeneratorSettings withHiddenPockets(int count) {
		return new GeneratorSettings(width, maxDeadEnds, maxBlockedPairs, loopDensity, teleportPairs, randomMegaGums,
		        secretDoors, count);
	}
}
