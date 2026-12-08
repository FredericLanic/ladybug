/**
  Copyright (C) 2021  Frédéric Lanic frederic.lanic@outlook.fr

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
package com.kycox.game.engine.maze;

import com.kycox.game.tools.Position;
import com.kycox.game.tools.Utils;
import com.kycox.game.engine.maze.path.UnitDijkstra;
import lombok.Getter;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;

/**
 * Le labyrinthe du niveau en cours, vu par les règles du jeu : les cases, les
 * gommes, les fruits, les téléportations et les positions de départ.
 *
 * <p>Étape 4.4 : ancien {@code ScreenData}, découpé par un « Extract Class ».
 * Il ne connaît plus ni les pixels ni la copie des cases servant au dessin des
 * murs : c'est {@code MazeOutline}, côté vue, qui la construit. Voir
 * {@code doc/patterns/extract-class.md}. Depuis 4.5, le mode lampe et le style
 * de dessin sont dans {@code LevelState}.</p>
 */
@Component
public final class Maze {
	@Getter
	private LevelStructure currentLevel;
	private List<ScreenBlock> dataScreenBlocks = new ArrayList<>();
	private int initNbrBlocksWithPoint = 0;
	/** Cases des zones cachées : leurs gommes sont un bonus, hors fin de niveau et hors pourcentage. */
	private Set<Position> hiddenCells = Set.of();
	/** Les murs « déguisés » : les murs du niveau et les cases cachées (vides s'il n'y a pas de zone cachée). */
	private Set<Position> disguisedWalls = Set.of();
	/** Les bordures du labyrinthe déguisé, pour toutes les cases (vide s'il n'y a pas de zone cachée). */
	private Map<Position, EnumSet<Border>> disguisedBorders = Map.of();
	private final ManageLevel manageLevel;

	/**
	 * Numéro de « forme » du labyrinthe : il augmente à chaque niveau préparé. La
	 * vue s'en sert pour savoir quand reconstruire le contour des murs.
	 */
	@Getter
	private int layoutVersion = 0;

	private final List<MazeChangeListener> listeners = new ArrayList<>();

	/**
	 * Cases libres coupées du départ de Ladybug au moment où le niveau est préparé
	 * (portes fermées) : les zones fermées derrière une porte. Leurs gommes sont un
	 * bonus, elles ne doivent pas empêcher de refermer une porte.
	 */
	private Set<Position> cutOffAtStart = Set.of();

	/** Ouverture dessinée de chaque porte, de 0 (fermée) à 1 (ouverte) ; absente = l'état du mur (7 bis.1). */
	private final Map<Position, Double> doorOpenness = new HashMap<>();
	/** Les portes dont un personnage à pouvoir s'approche : elles clignotent. */
	private final Set<Position> approachedDoors = new HashSet<>();

	public Maze(ManageLevel manageLevel) {
		this.manageLevel = manageLevel;
	}

	public void addNewFruit(int idRefFruit) {
		var currentScreenBlock = dataScreenBlocks.get(getRandomPosNumEatenPoint());
		currentScreenBlock.setIdRefFruit(idRefFruit);
	}

	public List<UnitDijkstra> convertToDjistraList() {
		List<UnitDijkstra> lstUnitDijkstra = new ArrayList<>();
		dataScreenBlocks.forEach(dataScreenBlock -> lstUnitDijkstra.add(new UnitDijkstra(dataScreenBlock)));
		return lstUnitDijkstra;
	}

	/**
	 * Les cases du niveau, en lecture seule (la vue en tire le contour des murs).
	 */
	public List<ScreenBlock> getScreenBlocks() {
		return Collections.unmodifiableList(dataScreenBlocks);
	}

	public Position getInitLadybugPos() {
		return Utils.convertBlockPointToGraphicPoint(currentLevel.getInitLadybugBlockPos());
	}

	public int getNbrBlocksWithEatenPoint() {
		return (int) dataScreenBlocks.stream().filter(ScreenBlock::isEatenPoint).count();
	}

	/** Les gommes qui comptent pour finir le niveau : celles des zones cachées (bonus) sont exclues. */
	public int getNbrBlocksWithPoint() {
		return (int) dataScreenBlocks.stream().filter(this::isCountedPoint).count();
	}

	/**
	 * Calcule une fois par niveau le labyrinthe « déguisé » : les cases cachées comptent comme des murs,
	 * et les bordures de toutes les cases (celles des voisines changent aussi) sont recalculées en conséquence.
	 * Une porte compte comme un mur tant qu'elle est fermée, comme dans le labyrinthe réel ; recalculé à chaque changement de mur.
	 */
	private void computeDisguise() {
		if (hiddenCells.isEmpty()) {
			disguisedWalls = Set.of();
			disguisedBorders = Map.of();
			return;
		}
		var walls = new HashSet<>(hiddenCells);
		dataScreenBlocks.stream().filter(ScreenBlock::isNotAccessible).map(ScreenBlock::getCoordinate)
		        .forEach(walls::add);
		var calculator = new MazeBorderCalculator(currentLevel.getNbrBlocksByLine(), currentLevel.getNbrLines(),
		        walls::contains);
		var borders = new HashMap<Position, EnumSet<Border>>();
		dataScreenBlocks.forEach(b -> borders.put(b.getCoordinate(), calculator.bordersOf(b.getCoordinate())));
		disguisedWalls = Set.copyOf(walls);
		disguisedBorders = borders;
	}

	/** Les murs du labyrinthe déguisé ; vide s'il n'y a pas de zone cachée. */
	public Set<Position> getDisguisedWalls() {
		return disguisedWalls;
	}

	/** Les bordures d'une case du labyrinthe déguisé (ensemble vide si le niveau n'a pas de zone cachée). */
	public EnumSet<Border> getDisguisedBorders(Position cell) {
		return disguisedBorders.getOrDefault(cell, EnumSet.noneOf(Border.class));
	}

	/** Cette case est-elle dans une zone cachée (ses gommes sont un bonus) ? */
	public boolean isHiddenCell(Position cell) {
		return hiddenCells.contains(cell);
	}

	private boolean isCountedPoint(ScreenBlock block) {
		return block.isPoint() && !hiddenCells.contains(block.getCoordinate());
	}

	public int getNbrLines() {
		return currentLevel.getNbrLines();
	}

	public int getPercentageEatenPoint() {
		return (initNbrBlocksWithPoint - getNbrBlocksWithPoint()) * 100 / initNbrBlocksWithPoint;
	}

	private int getPosNumEatenPoint(int numPoint) {
		return IntStream.range(0, dataScreenBlocks.size()).filter(i -> dataScreenBlocks.get(i).isEatenPoint())
				.limit(numPoint)
				.max()
				.orElse(0);
	}

	private int getPosNumPoint(int numPoint) {
		return IntStream.range(0, dataScreenBlocks.size()).filter(i -> isCountedPoint(dataScreenBlocks.get(i)))
				.limit(numPoint)
				.max()
				.orElse(0);
	}

	private int getRandomPosNumEatenPoint() {
		var nbrPoints = getNbrBlocksWithEatenPoint();
		var randomPoint = Utils.generateRandomInt(nbrPoints) + 1;
		return getPosNumEatenPoint(randomPoint);
	}

	private int getRandomPosNumPoint() {
		var nbrPoints = getNbrBlocksWithPoint();
		var randomPoint = Utils.generateRandomInt(nbrPoints) + 1;
		return getPosNumPoint(randomPoint);
	}

	public Position getRandomPosOnAPoint() {
		var pos = getRandomPosNumPoint();
		var yBlock = pos / currentLevel.getNbrBlocksByLine();
		var xBlock = pos % currentLevel.getNbrBlocksByLine();
		return new Position(xBlock, yBlock);
	}

	public Position getRevivorGhostPos() {
		return Utils.convertBlockPointToGraphicPoint(currentLevel.getGhostRegenerateBlockPoint());
	}

	public ScreenBlock getScreenBlock(Position posPoint) {
		return dataScreenBlocks.stream().filter(b -> b.getCoordinate().equals(posPoint)).findFirst().orElse(null);
	}

	public void setLevelMap(int numLevel, boolean isInGame) {
   		// récupération du level associé au numLevel
		currentLevel = manageLevel.getLevel(numLevel);
		// Création des blocks
		dataScreenBlocks = currentLevel.getLstBlocks();
		hiddenCells = currentLevel.getHiddenCells();
		computeDisguise();
		dataScreenBlocks.stream()
				.filter(b -> b.getCoordinate().equals(currentLevel.getGhostRegenerateBlockPoint()))
		        .forEach(ScreenBlock::addGhostReviver);
		if (isInGame) {
			// ajout des mega points aléatoires
			for (var i = 0; i < currentLevel.getNbrMegaPoints(); i++) {
				var randomPoint = getRandomPosOnAPoint();
				dataScreenBlocks.stream()
						.filter(b -> b.getCoordinate().equals(randomPoint))
				        .forEach(ScreenBlock::addMegaPoint);
			}
			// ajoute des points de téléportation s'il existe dans le level
			var teleportPoints = currentLevel.getTeleportPoints();
			for (Map.Entry<Position, Position> m : teleportPoints.entrySet()) {
				dataScreenBlocks.stream()
						.filter(b -> b.getCoordinate().equals(m.getKey()))
				        .forEach(sb -> sb.addTeleportation(m.getValue()));
			}
		}
		initNbrBlocksWithPoint = getNbrBlocksWithPoint();
		layoutVersion++;
		doorOpenness.clear();
		approachedDoors.clear();
		cutOffAtStart = computeCutOffCells();
	}

	/** Les portes du niveau en cours (cases fermées au départ), vide s'il n'y en a pas. */
	public List<Position> getDoors() {
		return currentLevel == null ? List.of() : currentLevel.getDoors();
	}

	/**
	 * L'ouverture dessinée d'une porte : 0 fermée, 1 ouverte, entre les deux
	 * pendant qu'elle glisse. Le passage n'est possible qu'à partir de la moitié
	 * (c'est le moment où le mur change vraiment, voir {@link DoorController}).
	 */
	public double getDoorOpenness(Position door) {
		return doorOpenness.getOrDefault(door, isWall(door) ? 0.0 : 1.0);
	}

	public boolean isDoorApproached(Position door) {
		return approachedDoors.contains(door);
	}

	public void setDoorApproached(Position door, boolean approached) {
		if (approached) {
			approachedDoors.add(door);
		} else {
			approachedDoors.remove(door);
		}
	}

	public void setDoorOpenness(Position door, double openness) {
		doorOpenness.put(door, openness);
	}

	/** Inscrit un observateur, prévenu après chaque changement de mur. */
	public void addListener(MazeChangeListener listener) {
		listeners.add(listener);
	}

	/**
	 * Seul point d'entrée pour ouvrir ou fermer un mur en cours de partie
	 * (étape 7 bis.0). Le changement est refusé (retour {@code false}) si :
	 * <ul>
	 *   <li>la case n'existe pas ou est déjà dans l'état voulu ;</li>
	 *   <li>on ferme une case qui porte une gomme, un téléporteur, la case de
	 *   renaissance des fantômes ou le départ de Ladybug ;</li>
	 *   <li>on ferme une case et une gomme devient inaccessible ({@link ReachabilityChecker}).</li>
	 * </ul>
	 * Sinon la case change, les bordures d'elle et de ses voisines sont recalculées,
	 * {@code layoutVersion} augmente (la vue redessine les murs) et les observateurs
	 * reçoivent un {@link MazeChangeEvent}.
	 *
	 * @return {@code true} si le changement a été appliqué
	 */
	public boolean setWall(Position cell, boolean wall) {
		var block = getScreenBlock(cell);
		if (block == null || block.isNotAccessible() == wall) {
			return false;
		}
		if (wall && !canClose(block)) {
			return false;
		}
		block.setWall(wall);
		if (wall && !pointsStillReachable()) {
			block.setWall(false);
			return false;
		}
		recomputeBordersAround(cell);
		computeDisguise(); // une porte ouverte est ouverte aussi dans le labyrinthe déguisé : les contours se raccordent
		layoutVersion++;
		var event = new MazeChangeEvent(cell, wall);
		listeners.forEach(l -> l.mazeChanged(event));
		return true;
	}

	private boolean canClose(ScreenBlock block) {
		return !(block.isPoint() || block.isMegaPoint() || block.isTeleportation() || block.isGhostReviver()
		        || block.getCoordinate().equals(currentLevel.getInitLadybugBlockPos()));
	}

	/** Les cases libres que Ladybug ne peut pas atteindre depuis son départ, dans l'état actuel du labyrinthe. */
	private Set<Position> computeCutOffCells() {
		var reachable = newReachabilityChecker().reachableFrom(currentLevel.getInitLadybugBlockPos(), this::isWall);
		var cutOff = new HashSet<Position>();
		dataScreenBlocks.stream().filter(b -> !b.isNotAccessible()).map(ScreenBlock::getCoordinate)
		        .filter(c -> !reachable.contains(c)).forEach(cutOff::add);
		return cutOff;
	}

	private ReachabilityChecker newReachabilityChecker() {
		return new ReachabilityChecker(currentLevel.getNbrBlocksByLine(), currentLevel.getNbrLines(),
		        currentLevel.getTeleportPoints());
	}

	/** Les gommes qui étaient accessibles au départ le restent (celles d'une zone fermée derrière une porte sont un bonus). */
	private boolean pointsStillReachable() {
		var points = dataScreenBlocks.stream().filter(b -> b.isPoint() || b.isMegaPoint())
		        .map(ScreenBlock::getCoordinate).filter(c -> !cutOffAtStart.contains(c)).toList();
		var checker = newReachabilityChecker();
		return checker.allReachable(currentLevel.getInitLadybugBlockPos(), points, this::isWall);
	}

	private boolean isWall(Position p) {
		var block = getScreenBlock(p);
		return block == null || block.isNotAccessible();
	}

	private void recomputeBordersAround(Position cell) {
		var calculator = new MazeBorderCalculator(currentLevel.getNbrBlocksByLine(), currentLevel.getNbrLines(),
		        this::isWall);
		var toUpdate = new HashSet<Position>();
		toUpdate.add(cell);
		for (var side : Border.values()) {
			toUpdate.add(new Position(cell.x() + side.dx(), cell.y() + side.dy()));
		}
		toUpdate.forEach(p -> {
			var block = getScreenBlock(p);
			if (block != null) {
				block.setBorders(calculator.bordersOf(p));
			}
		});
	}

	/**
	 * Suppression du point (ou du fruit) dans la case que Ladybug vient de manger.
	 *
	 * @param currentScreenBlock la case où se trouve Ladybug
	 * @param eatenAPoint        Ladybug vient de manger un point ou une méga-gomme
	 * @param eatenAFruit        Ladybug vient de manger un fruit
	 */
	public void updateScreenBlock(ScreenBlock currentScreenBlock, boolean eatenAPoint, boolean eatenAFruit) {
		if (eatenAPoint) {
			currentScreenBlock.removePoint();
			currentScreenBlock.addEatenPoint();
		}
		if (eatenAFruit) {
			currentScreenBlock.resetIdRefFruit();
		}
	}
}
