package com.kycox.game.snapshot;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.constant.game.GameMainConstants;
import com.kycox.game.constant.level.file.FileLevel;
import com.kycox.game.constant.level.file.LevelParser;
import com.kycox.game.engine.model.GameSnapshotFactory;
import com.kycox.game.testutil.LevelFixtures;
import com.kycox.game.tools.Position;

/** Le labyrinthe vu de l'extérieur : les zones cachées sont des murs pleins (chemins cachés). */
class MazeSnapshotDisguisedTest {
	private static final Position DOOR = new Position(2, 3);
	private static final List<Position> ZONE = List.of(new Position(3, 3), new Position(4, 3), new Position(5, 3),
	        new Position(6, 3), new Position(7, 3));
	private static final String HIDDEN = """
	        name: cachette
	        start: 1,1
	        regen: 5,5
	        door: 2,3
	        hidden: 3,3-7,3
	        ---
	        ###########
	        #.........#
	        #.#######.#
	        #.#.....#.#
	        #.#######.#
	        #.........#
	        ###########
	        """;
	private static final String PLAIN = """
	        name: simple
	        start: 1,1
	        regen: 5,5
	        ---
	        #####
	        #...#
	        #####
	        """;

	private static MazeSnapshot snapshotOf(String text) {
		return GameSnapshotFactory.mazeOf(LevelFixtures.mazeOf(new FileLevel(LevelParser.parse("t", text))));
	}

	@Test
	@DisplayName("Sans zone cachée, le labyrinthe déguisé est le labyrinthe lui-même")
	void withoutHiddenZoneItIsTheSameMaze() {
		var maze = snapshotOf(PLAIN);

		assertThat(maze.hiddenCells()).isEmpty();
		assertThat(maze.disguised()).isSameAs(maze);
	}

	@Test
	@DisplayName("Les cases cachées sont connues du labyrinthe réel")
	void realMazeKnowsItsHiddenCells() {
		assertThat(snapshotOf(HIDDEN).hiddenCells()).containsExactlyInAnyOrderElementsOf(ZONE);
	}

	@Test
	@DisplayName("Dans le labyrinthe déguisé, chaque case cachée est un mur")
	void hiddenCellsAreWallsWhenDisguised() {
		var disguised = snapshotOf(HIDDEN).disguised();

		for (var cell : ZONE) {
			assertThat(disguised.cellAt(cell).notAccessible()).as("mur en " + cell).isTrue();
		}
	}

	@Test
	@DisplayName("Dans le labyrinthe réel, les mêmes cases sont des couloirs")
	void hiddenCellsAreCorridorsWhenReal() {
		var real = snapshotOf(HIDDEN);

		for (var cell : ZONE) {
			assertThat(real.cellAt(cell).notAccessible()).as("couloir en " + cell).isFalse();
		}
	}

	@Test
	@DisplayName("Le labyrinthe déguisé ne montre ni zone cachée ni porte : il sert seulement à dessiner les murs")
	void disguisedMazeHasNoHiddenCellsNorDoors() {
		var real = snapshotOf(HIDDEN);
		var disguised = real.disguised();

		assertThat(real.doors()).extracting(DoorSnapshot::cell).containsExactly(DOOR);
		assertThat(disguised.hiddenCells()).isEmpty();
		assertThat(disguised.doors()).isEmpty();
	}

	@Test
	@DisplayName("Le labyrinthe déguisé a la même forme et le même numéro de forme")
	void disguisedMazeKeepsTheShape() {
		var real = snapshotOf(HIDDEN);
		var disguised = real.disguised();

		assertThat(disguised.layoutVersion()).isEqualTo(real.layoutVersion());
		assertThat(disguised.nbrBlocksByLine()).isEqualTo(real.nbrBlocksByLine());
		assertThat(disguised.nbrLines()).isEqualTo(real.nbrLines());
		assertThat(disguised.cells()).hasSameSizeAs(real.cells());
	}

	@Test
	@DisplayName("Les cases hors zone cachée ont les mêmes murs dans les deux labyrinthes")
	void otherCellsKeepTheirWalls() {
		var real = snapshotOf(HIDDEN);
		var disguised = real.disguised();

		for (var cell : real.cells()) {
			if (!ZONE.contains(cell.coordinate())) {
				assertThat(disguised.cellAt(cell.coordinate()).notAccessible()).as(cell.coordinate().toString())
				        .isEqualTo(cell.notAccessible());
			}
		}
	}

	@Test
	@DisplayName("Le labyrinthe déguisé n'a aucune gomme : on ne voit pas ce qui est caché")
	void disguisedMazeShowsNoPointsNorFruits() {
		var disguised = snapshotOf(HIDDEN).disguised();

		assertThat(disguised.cells()).noneMatch(CellSnapshot::point);
		assertThat(disguised.cells()).noneMatch(CellSnapshot::megaPoint);
		assertThat(disguised.cells()).allMatch(c -> c.idRefFruit() == GameMainConstants.NOFRUITID);
	}

	@Test
	@DisplayName("Déguiser un labyrinthe déjà déguisé ne change plus rien")
	void disguisingTwiceChangesNothing() {
		var disguised = snapshotOf(HIDDEN).disguised();

		assertThat(disguised.disguised()).isSameAs(disguised);
	}

	@Test
	@DisplayName("cellAt renvoie null hors du labyrinthe")
	void cellAtOutsideIsNull() {
		var maze = snapshotOf(HIDDEN);

		assertThat(maze.cellAt(new Position(-1, 0))).isNull();
		assertThat(maze.cellAt(new Position(0, -1))).isNull();
		assertThat(maze.cellAt(new Position(maze.nbrBlocksByLine(), 0))).isNull();
		assertThat(maze.cellAt(new Position(0, maze.nbrLines()))).isNull();
		assertThat(maze.cellAt(new Position(0, 0))).isNotNull();
	}

	@Test
	@DisplayName("Les cases cachées sont copiées : modifier l'ensemble d'origine ne change rien")
	void hiddenCellsAreCopied() {
		var source = new java.util.HashSet<>(Set.of(new Position(3, 3)));
		var maze = new MazeSnapshot(1, 5, 5, List.of(), List.of(), source);

		source.add(new Position(4, 4));

		assertThat(maze.hiddenCells()).containsExactly(new Position(3, 3));
	}
}
