package com.kycox.game.engine.maze;

import java.util.EnumSet;
import java.util.function.Predicate;

import com.kycox.game.tools.Position;

/**
 * Calcule les bordures de chaque case d'une grille, en un seul endroit
 * (étape 7C). Remplace le calcul de {@code FileLevel.screenBlockValue()} et la
 * passe de réparation de {@code CheckScreenBlockBorders}.
 *
 * <p>Règles :</p>
 * <ul>
 *   <li>une case au bord de la grille a une bordure vers l'extérieur, que ce soit
 *   un mur ou non ;</li>
 *   <li>entre deux cases voisines, il y a une bordure des deux côtés dès que l'une
 *   est un mur et l'autre non (un mur a donc une bordure vers chaque voisin libre,
 *   et une case libre vers chaque voisin mur) ;</li>
 *   <li>entre deux murs, ou entre deux cases libres, il n'y en a pas.</li>
 * </ul>
 *
 * <p>La symétrie (une bordure à droite de A est une bordure à gauche de sa voisine B)
 * découle de la règle : on ne la « répare » plus après coup.</p>
 */
public final class MazeBorderCalculator {
	private final int width;
	private final int height;
	private final Predicate<Position> isWall;

	/**
	 * @param width  nombre de colonnes de la grille
	 * @param height nombre de lignes de la grille
	 * @param isWall dit si une case de la grille est un mur
	 */
	public MazeBorderCalculator(int width, int height, Predicate<Position> isWall) {
		this.width = width;
		this.height = height;
		this.isWall = isWall;
	}

	/** Les bordures de la case {@code position} (ensemble vide s'il n'y en a aucune). */
	public EnumSet<Border> bordersOf(Position position) {
		var borders = EnumSet.noneOf(Border.class);
		var wall = isWall.test(position);
		for (var side : Border.values()) {
			var neighbour = new Position(position.x() + side.dx(), position.y() + side.dy());
			if (!isInside(neighbour) || isWall.test(neighbour) != wall) {
				borders.add(side);
			}
		}
		return borders;
	}

	private boolean isInside(Position p) {
		return p.x() >= 0 && p.x() < width && p.y() >= 0 && p.y() < height;
	}
}
