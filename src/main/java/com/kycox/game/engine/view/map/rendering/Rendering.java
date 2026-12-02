package com.kycox.game.engine.view.map.rendering;

import com.kycox.game.engine.view.map.MazeOutline;

import java.awt.Graphics2D;

/**
 * Un style de dessin des murs du labyrinthe (traits fins, tuiles, etc.). Le
 * style à utiliser est choisi par le niveau ({@code LevelRendering}) et trouvé
 * par {@link DisplayRendering}.
 */
public interface Rendering {
	/**
	 * Dessine les murs d'une case.
	 *
	 * @param g2d     surface de dessin
	 * @param outline contour du labyrinthe
	 * @param x       abscisse du coin haut-gauche de la case, en pixels
	 * @param y       ordonnée du coin haut-gauche de la case, en pixels
	 */
	void displayScreenBlockBorders(Graphics2D g2d, MazeOutline outline, int x, int y);
}
