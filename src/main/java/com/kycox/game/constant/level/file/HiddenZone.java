package com.kycox.game.constant.level.file;

import com.kycox.game.tools.Position;

/**
 * Une zone cachée : un rectangle de cases, en général un couloir, que la vue
 * cache de l'extérieur, même sans mode lampe (étape 7.1, « chemins cachés »).
 *
 * <p>Les deux coins sont inclus. Ils peuvent être donnés dans n'importe quel
 * ordre : le constructeur les range pour que {@code from} soit en haut à gauche.
 *
 * @param from coin en haut à gauche
 * @param to   coin en bas à droite
 */
public record HiddenZone(Position from, Position to) {

	public HiddenZone {
		var topLeft = new Position(Math.min(from.x(), to.x()), Math.min(from.y(), to.y()));
		var bottomRight = new Position(Math.max(from.x(), to.x()), Math.max(from.y(), to.y()));
		from = topLeft;
		to = bottomRight;
	}

	/** Toutes les cases de la zone, coins compris. */
	public java.util.List<Position> cells() {
		var cells = new java.util.ArrayList<Position>();
		for (var y = from.y(); y <= to.y(); y++) {
			for (var x = from.x(); x <= to.x(); x++) {
				cells.add(new Position(x, y));
			}
		}
		return cells;
	}

	/** Vrai si la case donnée est dans la zone (bords compris). */
	public boolean contains(Position p) {
		return p.x() >= from.x() && p.x() <= to.x() && p.y() >= from.y() && p.y() <= to.y();
	}
}
