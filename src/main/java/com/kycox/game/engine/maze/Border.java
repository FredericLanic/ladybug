package com.kycox.game.engine.maze;

/**
 * Un côté d'une case du labyrinthe où peut se trouver une bordure (un mur
 * infranchissable). Remplace les anciens bits {@code LEFT=1}, {@code UP=2},
 * {@code RIGHT=4} et {@code DOWN=8} de {@code ScreenBlock}.
 *
 * <p>Chaque côté connaît le déplacement qui mène à la case voisine
 * ({@link #dx()}, {@link #dy()}) et son côté opposé ({@link #opposite()}) :
 * une bordure à droite de la case A est une bordure à gauche de sa voisine B.</p>
 */
public enum Border {
	LEFT(-1, 0),
	UP(0, -1),
	RIGHT(1, 0),
	DOWN(0, 1);

	private final int dx;
	private final int dy;

	Border(int dx, int dy) {
		this.dx = dx;
		this.dy = dy;
	}

	/** Déplacement en colonnes pour atteindre la case voisine de ce côté. */
	public int dx() {
		return dx;
	}

	/** Déplacement en lignes pour atteindre la case voisine de ce côté. */
	public int dy() {
		return dy;
	}

	/** Le côté vu depuis la case voisine : à gauche devient à droite, en haut devient en bas. */
	public Border opposite() {
		return switch (this) {
			case LEFT -> RIGHT;
			case RIGHT -> LEFT;
			case UP -> DOWN;
			case DOWN -> UP;
		};
	}
}
