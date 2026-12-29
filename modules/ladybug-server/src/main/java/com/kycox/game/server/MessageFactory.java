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
package com.kycox.game.server;

import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import com.kycox.game.tools.Utils;
import com.kycox.game.snapshot.GhostSnapshot;
import com.kycox.game.protocol.ServerMessage.CellContent;
import com.kycox.game.protocol.ServerMessage.CellShape;
import com.kycox.game.protocol.ServerMessage.Frame;
import com.kycox.game.protocol.ServerMessage.Layout;
import com.kycox.game.protocol.ServerMessage.RevealedWall;
import com.kycox.game.protocol.ServerMessage.GhostLives;
import com.kycox.game.protocol.ServerMessage.TeamMember;
import com.kycox.game.snapshot.CellSnapshot;
import com.kycox.game.snapshot.DoorSnapshot;
import com.kycox.game.snapshot.GameSnapshot;
import com.kycox.game.snapshot.MazeSnapshot;
import com.kycox.game.constant.ladybug.LadybugStatus;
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
 * même règle que le bureau ({@link VisibilityRule}).
 *
 * <p>En mode lampe, un joueur ne reçoit que ce que sa propre lampe lui montre ;
 * un spectateur reçoit tout.
 *
 * <p>Seule exception, le mode debug ({@code ladybug.debug}, coupé d'origine) :
 * les cases des zones cachées et les données internes des fantômes partent aussi.
 * C'est le serveur qui l'autorise,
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

	/** Le voile du mode lampe est-il posé ? Alors chaque point de vue a sa propre image. */
	public boolean isVeiled(GameSnapshot snapshot) {
		return !VisibilityRule.of(snapshot, Perception.STANDARD).isEverythingVisible();
	}

	/** L'état de la partie à ce battement, tel qu'un spectateur le voit. */
	public Frame frame(GameSnapshot snapshot) {
		return frame(snapshot, null);
	}

	/**
	 * L'état de la partie à ce battement, pour le joueur d'un personnage.
	 *
	 * @param character le personnage tenu, ou {@code null} pour un spectateur ; un
	 *                  personnage qui n'est plus joué (fantôme éliminé) voit comme
	 *                  un spectateur
	 */
	public Frame frame(GameSnapshot snapshot, String character) {
		var maze = snapshot.maze();
		var visibility = VisibilityRule.of(snapshot, Perception.STANDARD);
		var revealed = visibility.revealedHiddenCells(maze.hiddenCells());
		var ghosts = snapshot.ghosts().stream()
		        .filter(ghost -> !visibility.isInsideUnrevealedHiddenZone(ghost.position(), maze.hiddenCells()))
		        .toList();
		var frame = new Frame(maze.layoutVersion(), snapshot.status(), snapshot.numLevel(), snapshot.score(),
		        snapshot.nbrPlayers(), snapshot.ladybugs(), team(snapshot), ghostLives(snapshot), ghosts, snapshot.litLampMode(),
		        visibility.isEverythingVisible() ? List.of() : visibility.observers(), contents(maze),
		        doors(maze, revealed), cells(maze, revealed), walls(maze, revealed), snapshot.scoreMessages(),
		        snapshot.sounds(), snapshot.opening());
		var own = visibility.isEverythingVisible() ? null : positionOf(snapshot, character);
		return own == null ? frame : seenFrom(own, character, frame);
	}

	/** Les vies des fantômes des joueurs : elles s'affichent même hors de la lampe. */
	private static List<GhostLives> ghostLives(GameSnapshot snapshot) {
		return snapshot.ghosts().stream().filter(GhostSnapshot::countsLives)
		        .map(ghost -> new GhostLives(ghost.name(), ghost.color(), ghost.leftLifes())).toList();
	}

	/** Les vies et l'état de tous les Ladybug : ils s'affichent même hors de la lampe. */
	private static List<TeamMember> team(GameSnapshot snapshot) {
		return snapshot.ladybugs().stream().map(ladybug -> new TeamMember(ladybug.name(), ladybug.color(),
		        ladybug.status(), ladybug.leftLifes(), ladybug.newLife(), ladybug.countsLives())).toList();
	}

	/**
	 * Où est le personnage joué ; {@code null} s'il n'y en a pas. À plusieurs, un Ladybug sans
	 * vie n'en a plus : son joueur regarde.
	 */
	private static Position positionOf(GameSnapshot snapshot, String character) {
		var played = snapshot.ladybugs().stream().filter(ladybug -> ladybug.name().equals(character)).findFirst();
		if (played.isPresent()) {
			var out = snapshot.ladybugs().size() > 1 && played.get().status() == LadybugStatus.DEAD;
			return out ? null : played.get().position();
		}
		return snapshot.ghosts().stream().filter(ghost -> !ghost.computed() && ghost.name().equals(character))
		        .map(GhostSnapshot::position).findFirst().orElse(null);
	}

	/** L'image réduite à ce que montre une seule lampe, celle du personnage en {@code own}. */
	private Frame seenFrom(Position own, String character, Frame all) {
		var lamp = new VisibilityRule(false, List.of(own), Perception.STANDARD);
		Predicate<Position> lit = pixels -> own.distance(pixels) <= lamp.lightRadiusInPixels();
		Predicate<Position> litCell = cell -> lit.test(Utils.convertBlockPointToGraphicPoint(cell));
		var ladybugs = all.ladybugs().stream()
		        .filter(ladybug -> ladybug.name().equals(character)
		                || lamp.isGhostVisible(ladybug.position(), false))
		        .toList();
		var ghosts = all.ghosts().stream()
		        .filter(ghost -> ghost.name().equals(character) || lamp.isGhostVisible(ghost.position(), false))
		        .map(ghost -> debug ? ghost : withoutSecrets(ghost)).toList();
		return new Frame(all.layoutVersion(), all.status(), all.numLevel(), all.score(), all.nbrPlayers(),
		        ladybugs, all.team(), all.ghostLives(), ghosts, all.litLampMode(),
		        List.of(own), all.contents().stream().filter(content -> litCell.test(content.coordinate())).toList(),
		        all.doors().stream().filter(door -> litCell.test(door.cell())).toList(),
		        all.revealedCells().stream().filter(cell -> litCell.test(cell.coordinate())).toList(),
		        all.revealedWalls().stream().filter(wall -> litCell.test(wall.coordinate())).toList(),
		        all.scoreMessages().stream().filter(message -> lit.test(message.position())).toList(), all.sounds(),
		        all.opening());
	}

	/** Sans ce que l'ordinateur prévoit pour ce fantôme : sa cible et sa façon de chasser. */
	private static GhostSnapshot withoutSecrets(GhostSnapshot ghost) {
		return new GhostSnapshot(ghost.name(), ghost.color(), ghost.position(), ghost.block(), ghost.direction(),
		        ghost.status(), ghost.computed(), ghost.leftLifes(), ghost.camouflage(), ghost.dying(),
		        ghost.toBeTeleported(), ghost.speedIndex(), null, 0, null);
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
