package com.kycox.game.engine.maze;

/**
 * Observateur des changements de mur : la vue (redessiner), les fantômes
 * (recalculer leur chemin) et, plus tard, le réseau s'y inscrivent via
 * {@link Maze#addListener(MazeChangeListener)}.
 */
@FunctionalInterface
public interface MazeChangeListener {
	void mazeChanged(MazeChangeEvent event);
}
