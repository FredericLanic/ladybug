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
package com.kycox.game.client;

import com.kycox.game.protocol.ServerMessage.CellContent;
import com.kycox.game.protocol.ServerMessage.CellShape;
import com.kycox.game.protocol.ServerMessage.Frame;
import com.kycox.game.protocol.ServerMessage.Layout;
import com.kycox.game.protocol.ServerMessage.RevealedWall;
import com.kycox.game.protocol.ServerMessage.TeamMember;
import com.kycox.game.snapshot.CellSnapshot;
import com.kycox.game.snapshot.GameSnapshot;
import com.kycox.game.snapshot.LivesSnapshot;
import com.kycox.game.snapshot.MazeSnapshot;
import com.kycox.game.snapshot.Viewpoint;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.tools.Position;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * Reconstruit la photo de la partie à partir des messages du serveur, pour que les
 * vues d'un jeu local la dessinent telle quelle.
 *
 * <p>Le serveur tait les zones cachées : les cases qu'il dévoile sont fondues dans le
 * labyrinthe. Les vues gardent l'image des murs tant que le numéro de plan ne change
 * pas ; ce numéro est donc compté ici, et change avec les murs montrés. Il est
 * négatif, pour ne jamais tomber sur celui d'un labyrinthe local.</p>
 */
public class SnapshotAssembler {

	/** -1 veut dire « aucun plan » pour les vues : on commence en dessous. */
	private static final int BEFORE_FIRST_VERSION = -1;

	private Layout layout;
	private List<CellShape> shownWalls = List.of();
	private int version = BEFORE_FIRST_VERSION;

	public void layout(Layout received) {
		layout = received;
		shownWalls = List.of();
	}

	/**
	 * @param character le personnage de ce poste, ou {@code null} pour un spectateur
	 * @return la photo ; vide tant que le plan de cette image n'est pas arrivé. Compte
	 *         aussi un nouveau numéro de plan quand les murs montrés ont changé
	 */
	public Optional<GameSnapshot> snapshot(Frame frame, String character) {
		if (layout == null || layout.layoutVersion() != frame.layoutVersion()) {
			return Optional.empty();
		}
		return Optional.of(new GameSnapshot(frame.status(), frame.numLevel(), frame.score(), frame.nbrPlayers(),
		        frame.ladybugs(), frame.ghosts(), maze(frame), frame.litLampMode(), layout.levelRendering(),
		        frame.scoreMessages(), frame.sounds(), lives(frame), new Viewpoint.Remote(character, frame.lamps()))
		        .withOpening(frame.opening()));
	}

	private MazeSnapshot maze(Frame frame) {
		var cells = cells(frame);
		followWalls(cells);
		return new MazeSnapshot(version, layout.nbrBlocksByLine(), layout.nbrLines(), cells, frame.doors());
	}

	private void followWalls(List<CellSnapshot> cells) {
		var walls = cells.stream().map(SnapshotAssembler::wallsOf).toList();
		if (!walls.equals(shownWalls)) {
			shownWalls = walls;
			version--;
		}
	}

	private static CellShape wallsOf(CellSnapshot cell) {
		return new CellShape(cell.borderLeft(), cell.borderUp(), cell.borderRight(), cell.borderDown(),
		        cell.notAccessible(), cell.ghostReviver(), cell.teleportation());
	}

	private List<CellSnapshot> cells(Frame frame) {
		var contents = byCoordinate(frame.contents(), CellContent::coordinate);
		var revealed = byCoordinate(frame.revealedCells(), CellSnapshot::coordinate);
		var walls = byCoordinate(frame.revealedWalls(), RevealedWall::coordinate);
		return IntStream.range(0, layout.cells().size()).mapToObj(index -> {
			var coordinate = new Position(index % layout.nbrBlocksByLine(), index / layout.nbrBlocksByLine());
			var cell = revealed.containsKey(coordinate) ? revealed.get(coordinate)
			        : cell(coordinate, layout.cells().get(index), contents.get(coordinate));
			return walls.containsKey(coordinate) ? rebuilt(cell, walls.get(coordinate)) : cell;
		}).toList();
	}

	private static <T> Map<Position, T> byCoordinate(List<T> items, Function<T, Position> coordinate) {
		return items.stream().collect(Collectors.toMap(coordinate, Function.identity()));
	}

	/** @param content ce que la case contient, ou {@code null} si elle est vide */
	private static CellSnapshot cell(Position coordinate, CellShape shape, CellContent content) {
		var held = content != null ? content
		        : new CellContent(coordinate, false, false, GameMainConstants.NOFRUITID);
		return new CellSnapshot(coordinate, shape.borderLeft(), shape.borderUp(), shape.borderRight(),
		        shape.borderDown(), shape.notAccessible(), held.point(), held.megaPoint(), shape.ghostReviver(),
		        shape.teleportation(), held.idRefFruit());
	}

	/** La case avec ses vrais murs, son contenu inchangé. */
	private static CellSnapshot rebuilt(CellSnapshot cell, RevealedWall wall) {
		return new CellSnapshot(cell.coordinate(), wall.borderLeft(), wall.borderUp(), wall.borderRight(),
		        wall.borderDown(), wall.notAccessible(), cell.point(), cell.megaPoint(), cell.ghostReviver(),
		        cell.teleportation(), cell.idRefFruit());
	}

	private static List<LivesSnapshot> lives(Frame frame) {
		Stream<LivesSnapshot> ofLadybugs = frame.team().stream().filter(TeamMember::countsLives)
		        .map(member -> new LivesSnapshot.OfLadybug(member.name(), member.color(), member.leftLifes()));
		Stream<LivesSnapshot> ofGhosts = frame.ghostLives().stream()
		        .map(ghost -> new LivesSnapshot.OfGhost(ghost.name(), ghost.color(), ghost.leftLifes()));
		return Stream.concat(ofLadybugs, ofGhosts).toList();
	}
}
