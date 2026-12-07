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

	/** Les réglages par défaut : 15 × 15, jusqu'à 4 culs-de-sac, 3 paires de blocs, 1 téléporteur. */
	public static GeneratorSettings defaults() {
		return builder().build();
	}

	/** Un constructeur de réglages, parti des valeurs par défaut : on ne nomme que ce qui change. */
	public static Builder builder() {
		return new Builder();
	}

	/** Un constructeur parti de ces réglages, pour en fabriquer une variante. */
	public Builder toBuilder() {
		return new Builder().width(width).maxDeadEnds(maxDeadEnds).maxBlockedPairs(maxBlockedPairs)
		        .loopDensity(loopDensity).teleportPairs(teleportPairs).randomMegaGums(randomMegaGums)
		        .secretDoors(secretDoors).hiddenPockets(hiddenPockets);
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
		return toBuilder().width(newWidth).build();
	}

	/** Les mêmes réglages avec ce nombre de raccourcis secrets. */
	public GeneratorSettings withSecretDoors(int count) {
		return toBuilder().secretDoors(count).build();
	}

	/** Les mêmes réglages avec ce nombre de cachettes. */
	public GeneratorSettings withHiddenPockets(int count) {
		return toBuilder().hiddenPockets(count).build();
	}

	/**
	 * Constructeur pas à pas des réglages (pattern <b>Builder</b>, étape 7 bis.3).
	 *
	 * <p>Huit nombres à la suite, comme {@code new GeneratorSettings(15, 4, 3, 0.15, 1, 4, 0, 0)}, ne disent pas
	 * lequel est quoi. Ici chaque valeur est nommée, les autres gardent leur valeur par défaut, et
	 * {@link #build()} vérifie le tout d'un coup (via le constructeur du record).</p>
	 */
	public static final class Builder {
		private int width = 15;
		private int maxDeadEnds = 4;
		private int maxBlockedPairs = 3;
		private double loopDensity = 0.15;
		private int teleportPairs = 1;
		private int randomMegaGums = 4;
		private int secretDoors;
		private int hiddenPockets;

		private Builder() {
		}

		/** Largeur en cases : 15, 17, 19 ou 21. */
		public Builder width(int value) {
			width = value;
			return this;
		}

		/** Nombre maximal de culs-de-sac. */
		public Builder maxDeadEnds(int value) {
			maxDeadEnds = value;
			return this;
		}

		/** Nombre maximal de paires de carrefours bouchés. */
		public Builder maxBlockedPairs(int value) {
			maxBlockedPairs = value;
			return this;
		}

		/** Probabilité (de 0 à 1) d'ajouter une boucle. */
		public Builder loopDensity(double value) {
			loopDensity = value;
			return this;
		}

		/** Nombre de paires de téléporteurs. */
		public Builder teleportPairs(int value) {
			teleportPairs = value;
			return this;
		}

		/** Nombre de méga-gommes tirées au hasard. */
		public Builder randomMegaGums(int value) {
			randomMegaGums = value;
			return this;
		}

		/** Nombre de raccourcis secrets. */
		public Builder secretDoors(int value) {
			secretDoors = value;
			return this;
		}

		/** Nombre de cachettes. */
		public Builder hiddenPockets(int value) {
			hiddenPockets = value;
			return this;
		}

		/** Les réglages, vérifiés : une valeur impossible lève {@link IllegalArgumentException}. */
		public GeneratorSettings build() {
			return new GeneratorSettings(width, maxDeadEnds, maxBlockedPairs, loopDensity, teleportPairs,
			        randomMegaGums, secretDoors, hiddenPockets);
		}
	}
}
