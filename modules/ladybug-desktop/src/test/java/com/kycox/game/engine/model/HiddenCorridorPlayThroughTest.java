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
package com.kycox.game.engine.model;

import com.kycox.game.body.LadybugsGroup;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.body.GhostsGroup;
import com.kycox.game.body.ghost.Ghost;
import com.kycox.game.body.ladybug.Ladybug;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.maze.FileLevel;
import com.kycox.game.constant.level.file.LevelParser;
import com.kycox.game.maze.ManageLevel;
import com.kycox.game.maze.Maze;
import com.kycox.game.visibility.VisibilityRule;
import com.kycox.game.tools.Perception;
import com.kycox.game.tools.Position;
import com.kycox.game.tools.Utils;
import com.kycox.game.tools.maths.DoorPowerPolicy;

/**
 * Une partie scriptée sur le niveau d'essai des chemins cachés ({@code demo/hidden-demo.txt}) :
 * Ladybug (qui a le pouvoir d'ouvrir les portes au niveau 5) descend jusqu'à la porte, traverse le
 * couloir caché de bout en bout, puis repart à son point de départ, loin de la porte. À chaque battement, on regarde
 * la porte, ce que voit l'écran et le labyrinthe déguisé.
 */
class HiddenCorridorPlayThroughTest {
	private static final int SIZE = GameMainConstants.BLOCK_SIZE;
	/** Pixels parcourus par Ladybug à chaque battement. */
	private static final int STEP = 6;
	private static final Position DOOR = new Position(2, 3);
	private static final Set<Position> CORRIDOR = Set.of(new Position(3, 3), new Position(4, 3), new Position(5, 3),
	        new Position(6, 3), new Position(7, 3));

	/** Une image de la partie, à un battement. */
	private record Frame(Position ladybug, double openness, boolean approached, Set<Position> revealed,
	        boolean ladybugInTheDoor) {
	}

	private Maze maze;
	private Ladybug ladybug;
	private Doors doors;
	private Set<Position> hiddenCells;

	@BeforeEach
	void setUp() throws Exception {
		String text;
		try (var in = getClass().getResourceAsStream("/demo/hidden-demo.txt")) {
			text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
		}
		maze = new Maze(new ManageLevel(List.of(new FileLevel(LevelParser.parse("hidden-demo", text)))));
		maze.setLevelMap(1, false);
		ladybug = mock(Ladybug.class);
		var ghost = mock(Ghost.class);
		when(ghost.getName()).thenReturn("Krok");
		var farBlock = new Position(5, 5);
		when(ghost.getPositionBlock()).thenReturn(farBlock);
		when(ghost.getPosition()).thenReturn(Utils.convertBlockPointToGraphicPoint(farBlock));
		var group = mock(GhostsGroup.class);
		when(group.getGhosts()).thenReturn(List.of(ghost));
		var status = mock(CurrentProgramStatus.class);
		when(status.getNumLevel()).thenReturn(5);
		doors = new Doors(maze, new LadybugsGroup(List.of(ladybug)), group, status, Optional.of(DoorPowerPolicy.DEFAULT));
		doors.startLevel();
		hiddenCells = GameSnapshotFactory.mazeOf(maze).hiddenCells();
	}

	/** Place Ladybug à ce pixel et joue un battement ; renvoie l'image qui en résulte. */
	private Frame beatAt(Position pixels) {
		when(ladybug.getPosition()).thenReturn(pixels);
		when(ladybug.getPositionBlock()).thenReturn(new Position((pixels.x() + SIZE / 2) / SIZE,
		        (pixels.y() + SIZE / 2) / SIZE));
		doors.beat();
		var rule = new VisibilityRule(false, List.of(pixels), Perception.STANDARD);
		var doorPixels = Utils.convertBlockPointToGraphicPoint(DOOR);
		var inTheDoor = Math.abs(pixels.x() - doorPixels.x()) < SIZE && Math.abs(pixels.y() - doorPixels.y()) < SIZE;
		return new Frame(pixels, maze.getDoorOpenness(DOOR), maze.isDoorApproached(DOOR),
		        rule.revealedHiddenCells(hiddenCells), inTheDoor);
	}

	/** Ladybug marche en ligne droite jusqu'à cette case, {@link #STEP} pixels par battement. */
	private List<Frame> walkTo(Position from, Position blockTo) {
		var frames = new ArrayList<Frame>();
		var target = Utils.convertBlockPointToGraphicPoint(blockTo);
		var x = from.x();
		var y = from.y();
		while (x != target.x() || y != target.y()) {
			x += Integer.signum(target.x() - x) * Math.min(STEP, Math.abs(target.x() - x));
			y += Integer.signum(target.y() - y) * Math.min(STEP, Math.abs(target.y() - y));
			frames.add(beatAt(new Position(x, y)));
		}
		return frames;
	}

	/** Départ loin de la porte, en (9,1) : à plus de 2,5 cases, elle ne clignote pas. */
	private static final Position FAR_START = new Position(9, 1);

	/** Le parcours complet : départ (9,1), porte, bout du couloir (7,3), retour au départ. */
	private List<Frame> wholeTrip() {
		var frames = new ArrayList<Frame>();
		frames.add(beatAt(Utils.convertBlockPointToGraphicPoint(FAR_START)));
		for (var leg : List.of(new Position(1, 1), new Position(1, 3), new Position(7, 3), new Position(1, 3),
		        new Position(1, 1), FAR_START)) {
			frames.addAll(walkTo(frames.get(frames.size() - 1).ladybug(), leg));
		}
		return frames;
	}

	@Test
	@DisplayName("Au départ, la porte est fermée, rien ne clignote et la zone cachée ne montre rien")
	void atTheStartNothingShows() {
		var start = beatAt(Utils.convertBlockPointToGraphicPoint(FAR_START));

		assertThat(start.openness()).isZero();
		assertThat(start.approached()).isFalse();
		assertThat(start.revealed()).isEmpty();
		assertThat(maze.getScreenBlock(DOOR).isNotAccessible()).isTrue();
	}

	@Test
	@DisplayName("Ladybug ne se heurte jamais à la porte : dès qu'elle la chevauche, elle est ouverte")
	void ladybugNeverHitsAClosedDoor() {
		for (var frame : wholeTrip()) {
			if (frame.ladybugInTheDoor()) {
				assertThat(frame.openness()).as("porte quand Ladybug est en %s", frame.ladybug())
				        .isGreaterThanOrEqualTo(0.5);
			}
		}
	}

	@Test
	@DisplayName("La porte clignote avant de s'ouvrir")
	void theDoorBlinksBeforeItOpens() {
		var frames = wholeTrip();

		var firstApproached = indexOf(frames, Frame::approached);
		var firstOpening = indexOf(frames, f -> f.openness() > 0);

		assertThat(firstApproached).as("la porte s'est signalée").isGreaterThanOrEqualTo(0);
		assertThat(firstOpening).as("la porte s'est ouverte").isGreaterThanOrEqualTo(0);
		assertThat(firstApproached).isLessThanOrEqualTo(firstOpening);
	}

	@Test
	@DisplayName("Tant que Ladybug n'est ni dans la zone cachée ni à côté, l'écran ne révèle rien")
	void nothingIsRevealedOutsideTheZone() {
		for (var frame : wholeTrip()) {
			var centreBlockX = (frame.ladybug().x() + SIZE / 2) / SIZE;
			var centreBlockY = (frame.ladybug().y() + SIZE / 2) / SIZE;
			if (centreBlockX <= 1 || centreBlockX >= 9 || centreBlockY <= 1) {
				assertThat(frame.revealed()).as("en %s", frame.ladybug()).isEmpty();
			}
		}
	}

	@Test
	@DisplayName("Au fond du couloir, on voit la case de Ladybug et ses voisines, pas le reste")
	void insideTheCorridorOnlyTheSurroundingsShow() {
		var frame = beatAt(Utils.convertBlockPointToGraphicPoint(new Position(5, 3)));

		assertThat(frame.revealed()).containsExactlyInAnyOrder(new Position(4, 3), new Position(5, 3),
		        new Position(6, 3));
	}

	@Test
	@DisplayName("Au bout du couloir, les cases révélées font partie de la zone cachée")
	void revealedCellsAreAlwaysHiddenCells() {
		for (var frame : wholeTrip()) {
			assertThat(CORRIDOR).containsAll(frame.revealed());
		}
	}

	@Test
	@DisplayName("Ladybug traverse le couloir de bout en bout : chaque case cachée est révélée au passage")
	void everyCorridorCellIsRevealedAtSomePoint() {
		var seen = new java.util.HashSet<Position>();
		wholeTrip().forEach(f -> seen.addAll(f.revealed()));

		assertThat(seen).isEqualTo(CORRIDOR);
	}

	@Test
	@DisplayName("La porte reste ouverte tout le long de la traversée, puis se referme après le retour")
	void theDoorClosesAgainAfterTheTrip() {
		var frames = wholeTrip();
		var last = frames.get(frames.size() - 1);

		// quelques battements de plus, Ladybug immobile au point de départ
		var settled = last;
		for (var i = 0; i < 15; i++) {
			settled = beatAt(last.ladybug());
		}

		assertThat(settled.openness()).isZero();
		assertThat(settled.approached()).isFalse();
		assertThat(maze.getScreenBlock(DOOR).isNotAccessible()).isTrue();
		assertThat(settled.revealed()).isEmpty();
	}

	@Test
	@DisplayName("Vu de l'extérieur, le couloir reste un mur plein pendant toute la partie")
	void theDisguisedMazeAlwaysShowsAWall() {
		for (var frame : wholeTrip()) {
			var disguised = GameSnapshotFactory.mazeOf(maze).disguised();
			for (var cell : CORRIDOR) {
				assertThat(disguised.cellAt(cell).notAccessible()).as("(%s) quand Ladybug est en %s", cell,
				        frame.ladybug()).isTrue();
			}
		}
	}

	@Test
	@DisplayName("Le labyrinthe réel garde le couloir caché ouvert pendant toute la partie")
	void theRealMazeKeepsTheCorridorOpen() {
		for (var frame : wholeTrip()) {
			for (var cell : CORRIDOR) {
				assertThat(maze.getScreenBlock(cell).isNotAccessible()).as("(%s) quand Ladybug est en %s", cell,
				        frame.ladybug()).isFalse();
			}
		}
	}

	private static int indexOf(List<Frame> frames, java.util.function.Predicate<Frame> test) {
		for (var i = 0; i < frames.size(); i++) {
			if (test.test(frames.get(i))) {
				return i;
			}
		}
		return -1;
	}
}
