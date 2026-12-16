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
package com.kycox.game.body.ladybug;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import com.kycox.game.body.ghost.Ghost;
import com.kycox.game.constant.ghost.GhostStatus;
import com.kycox.game.maze.Maze;
import com.kycox.game.maze.ScreenBlock;
import com.kycox.game.maze.path.DistanceMap;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.tools.Position;

/**
 * Le cerveau d'un Ladybug de l'ordinateur : à chaque battement, il choisit la
 * direction à demander, comme le ferait un joueur avec ses touches.
 *
 * <p>Il voit tout le labyrinthe, même en mode lampe, et ne tire rien au hasard :
 * deux parties identiques donnent les mêmes décisions. Dans l'ordre :</p>
 * <ol>
 *   <li><b>fuir</b> un fantôme dangereux à {@value #DANGER_DISTANCE} cases ou moins,
 *       vers la direction qui laisse le plus de place où arriver avant lui (jamais
 *       dans un cul-de-sac) ; sans effet tant que le Ladybug est protégé ;</li>
 *   <li><b>chasser</b> un fantôme effrayé à {@value #CHASE_DISTANCE} cases ou moins ;</li>
 *   <li>aller à la <b>méga-gomme</b> la plus proche quand un fantôme dangereux
 *       rôde à {@value #MEGA_POINT_DISTANCE} cases ou moins ;</li>
 *   <li>manger la <b>gomme ou le fruit</b> le plus proche, sauf ceux qu'un autre
 *       Ladybug atteint avant lui.</li>
 * </ol>
 *
 * <p>Les distances comptent les tunnels. Le pilote ne décide que lorsque le Ladybug
 * remplit une case : entre deux cases, il garde sa direction, même face à un
 * fantôme. En cours de case, la case du Ladybug est arrondie vers le haut ou la
 * gauche ; y décider faisait basculer les seuils et le Ladybug tremblait sur
 * place.</p>
 */
public final class LadybugPilot {
	/** En dessous de cette distance (en cases), un fantôme dangereux fait fuir. */
	public static final int DANGER_DISTANCE = 4;
	/** En dessous de cette distance (en cases), un fantôme dangereux fait chercher une méga-gomme. */
	public static final int MEGA_POINT_DISTANCE = 8;
	/** Au-delà de cette distance (en cases), un fantôme effrayé n'est pas chassé. */
	public static final int CHASE_DISTANCE = 10;

	private static final Position[] DIRECTIONS = { GameMainConstants.POINT_UP, GameMainConstants.POINT_LEFT,
	        GameMainConstants.POINT_RIGHT, GameMainConstants.POINT_DOWN };

	/**
	 * Choisit la direction à demander à ce battement.
	 *
	 * @param ladybug le Ladybug piloté
	 * @param ghosts  tous les fantômes de la partie
	 * @param all     tous les Ladybug en jeu (le Ladybug piloté peut en faire partie)
	 * @param maze    le labyrinthe
	 * @return la direction (la direction en cours entre deux cases), ou
	 *         {@link GameMainConstants#POINT_ZERO} s'il n'y a rien à faire de plus
	 *         (le Ladybug garde alors sa course)
	 */
	public Position decide(Ladybug ladybug, List<Ghost> ghosts, List<Ladybug> all, Maze maze) {
		if (!ladybug.isPerfectOnABlock()) {
			// redire la direction en cours efface aussi une ancienne demande de demi-tour
			return ladybug.getDirection();
		}
		var here = ladybug.getPositionBlock();
		var mine = DistanceMap.from(here, maze, true);
		// la distance qui compte est celle que le fantôme doit parcourir : les fantômes ne prennent pas les tunnels
		var ghostMaps = dangerousGhosts(ghosts).stream()
		        .map(g -> DistanceMap.from(g.getPositionBlock(), maze, false)).toList();

		if (!ladybug.isProtected()) {
			var threatened = ghostMaps.stream().anyMatch(map -> isWithin(map, here, DANGER_DISTANCE));
			if (threatened) {
				return flee(here, ghostMaps, maze);
			}
		}
		if (blockAt(maze, here).isTeleportation()) {
			// à l'entrée d'un tunnel, le Ladybug est téléporté à ce battement : un autre ordre arriverait trop tard
			// (un demi-tour demandé ici est pris de l'autre côté et le renvoie dans le tunnel, en boucle)
			return ladybug.getDirection();
		}
		var chased = chase(mine, ghosts);
		if (!chased.equals(GameMainConstants.POINT_ZERO)) {
			return chased;
		}
		if (ghostMaps.stream().anyMatch(map -> isWithin(map, here, MEGA_POINT_DISTANCE))) {
			var toMegaPoint = mine.nearest(cell -> blockAt(maze, cell).isMegaPoint());
			if (toMegaPoint.isPresent()) {
				return mine.firstStepTo(toMegaPoint.get());
			}
		}
		return eat(ladybug, mine, all, ghostMaps, maze);
	}

	private static List<Ghost> dangerousGhosts(List<Ghost> ghosts) {
		return ghosts.stream()
		        .filter(g -> g.getStatus() == GhostStatus.NORMAL || g.getStatus() == GhostStatus.AUTOGENERATED).toList();
	}

	/** Vrai si le fantôme de cette carte atteint cette case en {@code distance} pas ou moins. */
	private static boolean isWithin(DistanceMap ghostMap, Position cell, int distance) {
		var d = ghostMap.distanceTo(cell);
		return d != DistanceMap.UNREACHABLE && d <= distance;
	}

	/**
	 * Parmi les voisins ouverts, le meilleur pas pour fuir. Un pas qui ne
	 * rapproche pas du fantôme le plus proche passe avant ; parmi ceux-là, celui
	 * d'où le Ladybug arrive le premier au plus grand nombre de cases (le « territoire
	 * sûr », qui écarte les culs-de-sac), puis celui le plus loin des fantômes, puis
	 * l'ordre haut, gauche, droite, bas. Si tous les pas rapprochent (Ladybug
	 * acculé), le plus éloigné l'emporte.
	 */
	private Position flee(Position here, List<DistanceMap> ghostMaps, Maze maze) {
		var block = blockAt(maze, here);
		var hereGap = ghostDistance(ghostMaps, here);
		Escape best = null;
		for (var direction : DIRECTIONS) {
			if (isClosed(block, direction)) {
				continue;
			}
			var next = here.translate(direction.x(), direction.y());
			// sortir du labyrinthe par un tunnel : on arrive à l'autre bout, où les fantômes sont peut-être aussi
			var arrival = blockAt(maze, next) != null ? next : tunnelExit(block);
			if (arrival == null) {
				continue;
			}
			var gap = ghostDistance(ghostMaps, arrival);
			var territory = safeTerritory(DistanceMap.from(arrival, maze, true), ghostMaps, maze);
			var escape = new Escape(direction, gap >= hereGap, territory, gap);
			if (best == null || escape.isBetterThan(best)) {
				best = escape;
			}
		}
		return best == null ? GameMainConstants.POINT_ZERO : best.direction();
	}

	/** Un pas possible pour fuir, avec de quoi le comparer aux autres. */
	private record Escape(Position direction, boolean notCloser, int territory, int gap) {
		boolean isBetterThan(Escape other) {
			if (notCloser != other.notCloser) {
				return notCloser;
			}
			if (notCloser) {
				return territory != other.territory ? territory > other.territory : gap > other.gap;
			}
			return gap != other.gap ? gap > other.gap : territory > other.territory;
		}
	}

	/** Le nombre de cases où le Ladybug, parti de cette case, arrive avant tous les fantômes. */
	private static int safeTerritory(DistanceMap fromNext, List<DistanceMap> ghostMaps, Maze maze) {
		var safe = 0;
		for (var block : maze.getScreenBlocks()) {
			var cell = block.getCoordinate();
			var mine = fromNext.distanceTo(cell);
			if (mine != DistanceMap.UNREACHABLE && mine + 1 < ghostDistance(ghostMaps, cell)) {
				safe++;
			}
		}
		return safe;
	}

	/** La distance du fantôme le plus proche de cette case ; très grande si aucun n'y arrive. */
	private static int ghostDistance(List<DistanceMap> ghostMaps, Position cell) {
		var min = Integer.MAX_VALUE;
		for (var map : ghostMaps) {
			var d = map.distanceTo(cell);
			if (d != DistanceMap.UNREACHABLE) {
				min = Math.min(min, d);
			}
		}
		return min;
	}

	/** La case de ces coordonnées, ou {@code null} hors du labyrinthe. */
	private static ScreenBlock blockAt(Maze maze, Position cell) {
		var width = maze.getCurrentLevel().getNbrBlocksByLine();
		if (cell.x() < 0 || cell.x() >= width || cell.y() < 0 || cell.y() >= maze.getNbrLines()) {
			return null;
		}
		return maze.getScreenBlocks().get(cell.x() + cell.y() * width);
	}

	/** La case d'arrivée du tunnel de cette case, ou {@code null} si ce n'est pas un tunnel. */
	private static Position tunnelExit(ScreenBlock block) {
		return block.isTeleportation() ? block.getDestinationPoint() : null;
	}

	private static boolean isClosed(ScreenBlock block, Position direction) {
		if (direction.equals(GameMainConstants.POINT_UP)) {
			return block.isBorderUp();
		}
		if (direction.equals(GameMainConstants.POINT_LEFT)) {
			return block.isBorderLeft();
		}
		if (direction.equals(GameMainConstants.POINT_RIGHT)) {
			return block.isBorderRight();
		}
		return block.isBorderDown();
	}

	private static Position chase(DistanceMap mine, List<Ghost> ghosts) {
		var scaredCells = ghosts.stream().filter(g -> g.getStatus() == GhostStatus.SCARED)
		        .map(Ghost::getPositionBlock).toList();
		var target = mine.nearest(scaredCells::contains);
		if (target.isPresent() && mine.distanceTo(target.get()) <= CHASE_DISTANCE) {
			return mine.firstStepTo(target.get());
		}
		return GameMainConstants.POINT_ZERO;
	}

	/**
	 * Un autre Ladybug en jeu : sa carte des distances, sa gomme la plus proche, et s'il
	 * passe avant ce Ladybug dans la liste.
	 */
	private record Rival(DistanceMap map, Position target, boolean goesFirst) {
		/**
		 * Vrai si ce rival atteint cette case avant ce Ladybug, ou en même temps quand
		 * c'est sa propre cible et qu'il passe avant dans la liste.
		 */
		boolean claims(Position cell, DistanceMap mine) {
			if (!map.isReachable(cell)) {
				return false;
			}
			var difference = map.distanceTo(cell) - mine.distanceTo(cell);
			return difference < 0 || difference == 0 && goesFirst && cell.equals(target);
		}
	}

	/**
	 * La gomme ou le fruit le plus proche que nul autre Ladybug n'atteint avant ce Ladybug
	 * (à distance égale, celui qui est avant dans la liste prend sa propre gomme la plus proche : deux Ladybug de
	 * l'ordinateur au même endroit se séparent au lieu de jouer ensemble), de préférence
	 * hors de portée d'un fantôme dangereux (sinon le Ladybug s'approche d'une gomme
	 * gardée, fuit, revient, et ainsi de suite) ; à défaut, la plus proche.
	 */
	private static Position eat(Ladybug ladybug, DistanceMap mine, List<Ladybug> all, List<DistanceMap> ghostMaps,
	        Maze maze) {
		var myIndex = all.indexOf(ladybug);
		var rivals = new ArrayList<Rival>();
		for (var i = 0; i < all.size(); i++) {
			var other = all.get(i);
			if (other != ladybug && other.isAllowedToDoActions()) {
				var map = DistanceMap.from(other.getPositionBlock(), maze, true);
				rivals.add(new Rival(map, map.nearest(cell -> isFood(blockAt(maze, cell))).orElse(null), i < myIndex));
			}
		}
		Predicate<Position> free = cell -> isFood(blockAt(maze, cell))
		        && rivals.stream().noneMatch(rival -> rival.claims(cell, mine));
		var target = mine.nearest(free.and(cell -> ghostMaps.stream().noneMatch(map -> isWithin(map, cell, DANGER_DISTANCE))))
		        .or(() -> mine.nearest(free));
		return target.map(mine::firstStepTo).orElse(GameMainConstants.POINT_ZERO);
	}

	private static boolean isFood(ScreenBlock block) {
		return block.isPoint() || block.isMegaPoint() || block.getIdRefFruit() != GameMainConstants.NOFRUITID;
	}
}
