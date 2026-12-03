package com.kycox.game.engine.maze;

import com.kycox.game.tools.Position;

/**
 * Ce qui vient de changer dans le labyrinthe (patron Observer, étape 7 bis.0).
 *
 * @param cell case dont le mur a changé (coordonnées de bloc)
 * @param wall {@code true} si la case est devenue un mur, {@code false} si elle s'est ouverte
 */
public record MazeChangeEvent(Position cell, boolean wall) {
}
