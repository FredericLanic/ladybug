package com.kycox.game.constant.level.file;

import com.kycox.game.tools.Position;

/**
 * Une zone cachée : un rectangle de cases, en général un couloir, que le mode
 * lampe ne montre pas (étape 7.1, pouvoir « glisser un mur », 6.7).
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

	/** Vrai si la case donnée est dans la zone (bords compris). */
	public boolean contains(Position p) {
		return p.x() >= from.x() && p.x() <= to.x() && p.y() >= from.y() && p.y() <= to.y();
	}
}
