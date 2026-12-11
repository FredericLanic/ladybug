package com.kycox.game.server;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import com.kycox.game.protocol.ServerMessage.CellContent;
import com.kycox.game.protocol.ServerMessage.CellShape;
import com.kycox.game.protocol.ServerMessage.Frame;
import com.kycox.game.protocol.ServerMessage.Layout;
import com.kycox.game.protocol.ServerMessage.RevealedWall;
import com.kycox.game.snapshot.CellSnapshot;
import com.kycox.game.snapshot.DoorSnapshot;
import com.kycox.game.snapshot.GameSnapshot;
import com.kycox.game.snapshot.MazeSnapshot;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.tools.Perception;
import com.kycox.game.tools.Position;
import com.kycox.game.visibility.VisibilityRule;

/**
 * Traduit la photo de la partie en messages pour le navigateur (étape W2b).
 *
 * <p><b>Rien de caché ne part</b> : un joueur curieux lit tout ce qu'il reçoit.
 * Le labyrinthe envoyé est le labyrinthe déguisé ; les gommes, les portes et les
 * fantômes d'une zone cachée ne sont envoyés qu'une fois la zone révélée, avec la
 * même règle que le bureau ({@link VisibilityRule}). Le mode lampe n'est pas
 * encore filtré (W9).
 *
 * <p>Seule exception, le mode debug ({@code ladybug.debug}, coupé d'origine) :
 * les cases des zones cachées partent aussi. C'est le serveur qui l'autorise,
 * jamais le navigateur.
 */
public class MessageFactory {
	/** Ouverture à partir de laquelle une porte laisse passer, comme à l'écran du bureau. */
	private static final double PASSABLE_FROM = 0.5;

	private final boolean debug;

	public MessageFactory(boolean debug) {
		this.debug = debug;
	}

	/** La forme du labyrinthe, à envoyer quand {@code layoutVersion} change. */
	public Layout layout(GameSnapshot snapshot) {
		var maze = snapshot.maze();
		return new Layout(maze.layoutVersion(), maze.nbrBlocksByLine(), maze.nbrLines(), snapshot.levelRendering(),
		        IntStream.range(0, maze.cells().size()).mapToObj(index -> shape(maze, index)).toList(),
		        debug ? debugHiddenCells(maze) : List.of());
	}

	/** Les cases cachées, ligne par ligne. */
	private static List<Position> debugHiddenCells(MazeSnapshot maze) {
		return maze.hiddenCells().stream().sorted(Comparator.comparingInt(Position::y).thenComparingInt(Position::x))
		        .toList();
	}

	/** L'état de la partie à ce battement. */
	public Frame frame(GameSnapshot snapshot) {
		var maze = snapshot.maze();
		var visibility = VisibilityRule.of(snapshot, Perception.STANDARD);
		var revealed = visibility.revealedHiddenCells(maze.hiddenCells());
		var ghosts = snapshot.ghosts().stream()
		        .filter(ghost -> !visibility.isInsideUnrevealedHiddenZone(ghost.position(), maze.hiddenCells()))
		        .toList();
		return new Frame(maze.layoutVersion(), snapshot.status(), snapshot.numLevel(), snapshot.score(),
		        snapshot.nbrPlayers(), snapshot.ladybug(), ghosts, snapshot.litLampMode(), contents(maze),
		        doors(maze, revealed), cells(maze, revealed), walls(maze, revealed), snapshot.scoreMessages(),
		        snapshot.sounds());
	}

	/**
	 * La vraie forme des cases hors zone cachée qui entourent une case révélée
	 * (diagonales comprises, comme le déguisement), et des portes ouvertes qui
	 * mènent à une zone : sans elles, les traits ne se raccordent pas.
	 */
	private static List<RevealedWall> walls(MazeSnapshot maze, Set<Position> revealed) {
		var hidden = maze.hiddenCells();
		var openDoors = maze.doors().stream().filter(door -> door.openness() >= PASSABLE_FROM).map(DoorSnapshot::cell)
		        .filter(cell -> touches(cell, hidden)).collect(Collectors.toSet());
		return maze.cells().stream().filter(cell -> !hidden.contains(cell.coordinate()))
		        .filter(cell -> openDoors.contains(cell.coordinate()) || touches(cell.coordinate(), revealed))
		        .map(cell -> new RevealedWall(cell.coordinate(), cell.borderLeft(), cell.borderUp(), cell.borderRight(),
		                cell.borderDown(), cell.notAccessible()))
		        .toList();
	}

	/** L'une des 8 cases autour de {@code cell} est dans {@code cells}. */
	private static boolean touches(Position cell, Set<Position> cells) {
		return cells.stream()
		        .anyMatch(near -> Math.abs(near.x() - cell.x()) <= 1 && Math.abs(near.y() - cell.y()) <= 1);
	}

	/** La forme d'une case : murs du labyrinthe déguisé, décors seulement hors des zones cachées. */
	private static CellShape shape(MazeSnapshot maze, int index) {
		var real = maze.cells().get(index);
		var shown = maze.disguisedCells().isEmpty() ? real : maze.disguisedCells().get(index);
		var secret = maze.hiddenCells().contains(real.coordinate());
		return new CellShape(shown.borderLeft(), shown.borderUp(), shown.borderRight(), shown.borderDown(),
		        shown.notAccessible(), !secret && real.ghostReviver(), !secret && real.teleportation());
	}

	/** Les gommes et les fruits hors des zones cachées (ceux d'une case révélée voyagent avec elle). */
	private static List<CellContent> contents(MazeSnapshot maze) {
		return maze.cells().stream().filter(cell -> !maze.hiddenCells().contains(cell.coordinate()))
		        .filter(MessageFactory::holdsSomething)
		        .map(cell -> new CellContent(cell.coordinate(), cell.point(), cell.megaPoint(), cell.idRefFruit()))
		        .toList();
	}

	private static boolean holdsSomething(CellSnapshot cell) {
		return cell.point() || cell.megaPoint() || cell.idRefFruit() != GameMainConstants.NOFRUITID;
	}

	private static List<CellSnapshot> cells(MazeSnapshot maze, Set<Position> revealed) {
		return maze.cells().stream().filter(cell -> revealed.contains(cell.coordinate())).toList();
	}

	/** Les portes, sauf celles enfermées dans une zone que personne ne voit. */
	private static List<DoorSnapshot> doors(MazeSnapshot maze, Set<Position> revealed) {
		return maze.doors().stream().filter(door -> !isBuried(door.cell(), maze.hiddenCells(), revealed)).toList();
	}

	/** Cette case et ses quatre voisines sont-elles toutes cachées et non révélées ? */
	private static boolean isBuried(Position cell, Set<Position> hidden, Set<Position> revealed) {
		return List.of(cell, cell.translate(-1, 0), cell.translate(1, 0), cell.translate(0, -1), cell.translate(0, 1))
		        .stream().allMatch(near -> hidden.contains(near) && !revealed.contains(near));
	}
}
