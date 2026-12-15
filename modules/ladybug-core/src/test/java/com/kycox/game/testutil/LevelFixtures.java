/**
  Copyright (C) 2026  Frédéric Lanic frederic.lanic@outlook.fr

  This program is free software: you can redistribute it and/or modify
  it under the terms of the GNU General Public License as published by
  the Free Software Foundation, either version 3 of the License, or
  any later version.

  This program is distributed in the hope that it will be useful,
  but WITHOUT ANY WARRANTY; without even the implied warranty of
  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
  GNU General Public License for more details.

  You should have received a copy of the GNU General Public License
  along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package com.kycox.game.testutil;

import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.kycox.game.maze.LevelStructure;
import com.kycox.game.maze.FileLevel;
import com.kycox.game.constant.level.file.LevelLoader;
import com.kycox.game.maze.ManageLevel;
import com.kycox.game.maze.ScreenBlock;
import com.kycox.game.maze.Maze;
import com.kycox.game.tools.Position;

/**
 * Outils partagés par les tests qui ont besoin d'un vrai labyrinthe.
 * <p>
 * Aucun besoin de Spring : un {@link Maze} se construit à la main à
 * partir d'un niveau.
 */
public final class LevelFixtures {
	private LevelFixtures() {
	}

	/**
	 * Les niveaux du jeu, lus dans {@code levels/level-N.txt} du classpath (sans
	 * dossier externe, pour que les tests ne dépendent pas du dossier courant).
	 * Ils ne changent jamais pendant les tests : on les lit une seule fois.
	 */
	public static List<LevelStructure> activeLevels() {
		return LevelsHolder.LEVELS;
	}

	/** Le niveau numéro {@code number} du jeu, en comptant à partir de 1. */
	public static LevelStructure level(int number) {
		return activeLevels().get(number - 1);
	}

	/** Chargement paresseux et unique des niveaux (initialisation de classe, sûre entre threads). */
	private static final class LevelsHolder {
		static final List<LevelStructure> LEVELS = load();

		private static List<LevelStructure> load() {
			var levels = new ArrayList<LevelStructure>();
			new LevelLoader(Path.of("target", "no-external-levels")).loadAll()
			        .forEach(file -> levels.add(new FileLevel(file)));
			return List.copyOf(levels);
		}
	}

	/** Labyrinthe chargé comme au début d'une partie, sans l'aléatoire (méga-gommes, rendu). */
	public static Maze mazeOf(LevelStructure level) {
		var maze = new Maze(new ManageLevel(List.of(level)));
		maze.setLevelMap(1, false);
		return maze;
	}

	/**
	 * Distances (en nombre de cases) depuis {@code start}, par un parcours en
	 * largeur. Volontairement écrit sans rien reprendre de {@code DistanceMap} : il
	 * sert de référence indépendante. Les téléporteurs ne sont pas suivis.
	 */
	public static Map<Position, Integer> distancesFrom(Position start, Maze maze) {
		Map<Position, Integer> distances = new HashMap<>();
		var queue = new ArrayDeque<Position>();
		distances.put(start, 0);
		queue.add(start);
		while (!queue.isEmpty()) {
			var current = queue.poll();
			for (var next : openNeighbours(current, maze)) {
				if (!distances.containsKey(next)) {
					distances.put(next, distances.get(current) + 1);
					queue.add(next);
				}
			}
		}
		return distances;
	}

	/** Cases voisines atteignables en un pas (pas de mur entre les deux). */
	public static List<Position> openNeighbours(Position point, Maze maze) {
		ScreenBlock block = maze.getScreenBlock(point);
		var neighbours = new java.util.ArrayList<Position>();
		if (!block.isBorderUp()) {
			neighbours.add(new Position(point.x(), point.y() - 1));
		}
		if (!block.isBorderDown()) {
			neighbours.add(new Position(point.x(), point.y() + 1));
		}
		if (!block.isBorderLeft()) {
			neighbours.add(new Position(point.x() - 1, point.y()));
		}
		if (!block.isBorderRight()) {
			neighbours.add(new Position(point.x() + 1, point.y()));
		}
		return neighbours;
	}

	/** Nom court du niveau, pour l'affichage des tests paramétrés. */
	public static String nameOf(LevelStructure level) {
		return level instanceof FileLevel fileLevel ? fileLevel.file().name() : level.getClass().getSimpleName();
	}
}
