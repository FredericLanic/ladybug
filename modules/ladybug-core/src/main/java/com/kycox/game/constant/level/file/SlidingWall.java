package com.kycox.game.constant.level.file;

import com.kycox.game.tools.Position;

/**
 * Un mur glissant : l'arête entre deux cases voisines (étape 7.1, pouvoir
 * « glisser un mur », 6.7).
 *
 * <p>Le mur ne se trouve pas dans une case mais <b>entre</b> deux cases, c'est
 * pourquoi on donne les deux cases qu'il sépare. L'ordre n'a pas d'importance :
 * {@code (5,3)|(5,4)} et {@code (5,4)|(5,3)} désignent le même mur.
 *
 * @param first  une des deux cases
 * @param second l'autre case, voisine directe de la première (pas de diagonale)
 */
public record SlidingWall(Position first, Position second) {

	public SlidingWall {
		var distance = Math.abs(first.x() - second.x()) + Math.abs(first.y() - second.y());
		if (distance != 1) {
			throw new IllegalArgumentException(
			        "Un mur glissant sépare deux cases voisines, pas " + first + " et " + second);
		}
	}

	/** Vrai si ce mur sépare les deux cases données, dans n'importe quel ordre. */
	public boolean separates(Position a, Position b) {
		return first.equals(a) && second.equals(b) || first.equals(b) && second.equals(a);
	}
}
