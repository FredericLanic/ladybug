package com.kycox.game.maze;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.constant.level.file.LevelParser;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.tools.GameRandom;
import com.kycox.game.tools.Position;

/** Le labyrinthe du niveau : les gommes qui comptent, les fruits, le hasard, les portes et les zones cachées. */
class MazeRulesTest {
	/** Deux couloirs reliés par les côtés, une porte et une cachette. */
	private static final String LEVEL = """
	        name: règles
	        start: 0,2
	        regen: 4,2
	        megagums: 2
	        teleport: 0,0 <-> 4,0
	        door: 2,1
	        hidden: 2,2 - 2,2
	        ---
	        .....
	        .###.
	        .....
	        """;

	private Maze maze;

	@BeforeEach
	void setUp() {
		GameRandom.reseed(1);
		maze = mazeOf(LEVEL);
		maze.setLevelMap(1, false);
	}

	private static Maze mazeOf(String text) {
		var level = new FileLevel(LevelParser.parse("règles", text));
		return new Maze(new ManageLevel(List.of(level)));
	}

	private List<ScreenBlock> countedPoints() {
		return maze.getScreenBlocks().stream().filter(b -> b.isPoint() && !maze.isHiddenCell(b.getCoordinate()))
		        .toList();
	}

	private void eat(ScreenBlock block) {
		maze.updateScreenBlock(block, true, false);
	}

	@Test
	@DisplayName("seules les gommes hors zone cachée comptent pour finir le niveau")
	void hiddenPointsAreNotCounted() {
		assertThat(maze.isHiddenCell(new Position(2, 2))).isTrue();
		assertThat(maze.isHiddenCell(new Position(1, 2))).isFalse();
		assertThat(maze.getScreenBlock(new Position(2, 2)).isPoint()).isTrue();
		assertThat(maze.getNbrBlocksWithPoint()).isEqualTo(countedPoints().size()).isPositive();
		assertThat(maze.getNbrBlocksWithEatenPoint()).isZero();
		assertThat(maze.getPercentageEatenPoint()).isZero();
		assertThat(maze.getNbrLines()).isEqualTo(3);
	}

	@Test
	@DisplayName("une gomme mangée disparaît et fait monter le pourcentage")
	void eatingRaisesThePercentage() {
		var total = countedPoints().size();
		var points = countedPoints();

		eat(points.get(0));
		eat(points.get(1));
		eat(points.get(2));

		assertThat(points.get(0).isPoint()).isFalse();
		assertThat(points.get(0).isEatenPoint()).isTrue();
		assertThat(maze.getNbrBlocksWithEatenPoint()).isEqualTo(3);
		assertThat(maze.getNbrBlocksWithPoint()).isEqualTo(total - 3);
		assertThat(maze.getPercentageEatenPoint()).isEqualTo(300 / total);
	}

	@Test
	@DisplayName("sans rien avoir mangé, la case reste telle quelle ; le fruit mangé disparaît")
	void onlyWhatWasEatenIsRemoved() {
		var block = countedPoints().get(0);
		block.setIdRefFruit(3);

		maze.updateScreenBlock(block, false, false);

		assertThat(block.isPoint()).isTrue();
		assertThat(block.isEatenPoint()).isFalse();
		assertThat(block.getIdRefFruit()).isEqualTo(3);

		maze.updateScreenBlock(block, false, true);

		assertThat(block.getIdRefFruit()).isEqualTo(GameMainConstants.NOFRUITID);
		assertThat(block.isPoint()).isTrue();
	}

	@Test
	@DisplayName("un fruit apparaît à la place d'une gomme déjà mangée, n'importe laquelle")
	void aFruitAppearsWhereAPointWasEaten() {
		var first = countedPoints().get(1);
		var second = countedPoints().get(4);
		eat(first);
		eat(second);
		var served = new HashSet<Position>();

		for (var i = 0; i < 60; i++) {
			maze.addNewFruit(3);
			maze.getScreenBlocks().stream().filter(b -> b.getIdRefFruit() == 3).forEach(b -> {
				served.add(b.getCoordinate());
				b.resetIdRefFruit();
			});
		}

		assertThat(served).containsExactlyInAnyOrder(first.getCoordinate(), second.getCoordinate());
	}

	@Test
	@DisplayName("une position au hasard tombe sur n'importe quelle gomme qui compte, et seulement sur elles")
	void randomPositionsCoverExactlyTheCountedPoints() {
		var drawn = new HashSet<Position>();

		for (var i = 0; i < 500; i++) {
			drawn.add(maze.getRandomPosOnAPoint());
		}

		assertThat(drawn)
		        .containsExactlyInAnyOrderElementsOf(countedPoints().stream().map(ScreenBlock::getCoordinate).toList());
	}

	@Test
	@DisplayName("à la présentation, ni méga-gomme ni téléporteur ; le point de régénération est marqué")
	void outsideAGameNothingSpecialIsAdded() {
		assertThat(maze.getScreenBlocks()).noneMatch(ScreenBlock::isMegaPoint)
		        .noneMatch(ScreenBlock::isTeleportation);
		assertThat(maze.getScreenBlocks()).filteredOn(ScreenBlock::isGhostReviver)
		        .extracting(ScreenBlock::getCoordinate).containsExactly(new Position(4, 2));
	}

	@Test
	@DisplayName("en partie, les méga-gommes demandées et les téléporteurs sont posés")
	void aGameAddsMegaPointsAndTeleports() {
		var most = 0;
		for (var seed = 0; seed < 20; seed++) {
			GameRandom.reseed(seed);
			maze.setLevelMap(1, true);
			var megaPoints = (int) maze.getScreenBlocks().stream().filter(ScreenBlock::isMegaPoint).count();
			assertThat(megaPoints).isBetween(1, 2);
			most = Math.max(most, megaPoints);
		}

		assertThat(most).isEqualTo(2);
		assertThat(maze.getScreenBlocks()).filteredOn(ScreenBlock::isTeleportation)
		        .extracting(ScreenBlock::getCoordinate)
		        .containsExactlyInAnyOrder(new Position(0, 0), new Position(4, 0));
		assertThat(maze.getScreenBlock(new Position(0, 0)).getDestinationPoint()).isEqualTo(new Position(4, 0));
	}

	@Test
	@DisplayName("chaque niveau préparé change la version du dessin et referme les portes dessinées")
	void aNewLevelResetsTheDoorDrawing() {
		var door = new Position(2, 1);
		var version = maze.getLayoutVersion();
		maze.setDoorOpenness(door, 0.4);
		maze.setDoorApproached(door, true);
		assertThat(maze.getDoorOpenness(door)).isEqualTo(0.4);
		assertThat(maze.isDoorApproached(door)).isTrue();

		maze.setLevelMap(1, false);

		assertThat(maze.getLayoutVersion()).isEqualTo(version + 1);
		assertThat(maze.getDoorOpenness(door)).isZero();
		assertThat(maze.isDoorApproached(door)).isFalse();
	}

	@Test
	@DisplayName("sans réglage, l'ouverture dessinée d'une porte suit le mur")
	void theDoorDrawingFollowsTheWall() {
		var door = new Position(2, 1);
		assertThat(maze.getDoors()).containsExactly(door);
		assertThat(maze.getDoorOpenness(door)).isZero();

		maze.setWall(door, false);

		assertThat(maze.getDoorOpenness(door)).isEqualTo(1.0);
		maze.setDoorApproached(door, true);
		maze.setDoorApproached(door, false);
		assertThat(maze.isDoorApproached(door)).isFalse();
	}

	@Test
	@DisplayName("avant le premier niveau, il n'y a pas de porte")
	void noDoorBeforeTheFirstLevel() {
		assertThat(mazeOf(LEVEL).getDoors()).isEmpty();
	}

	@Test
	@DisplayName("le labyrinthe déguisé traite la cachette comme un mur et suit les portes")
	void theDisguiseHidesTheHiddenCells() {
		var hidden = new Position(2, 2);
		var door = new Position(2, 1);

		assertThat(maze.getDisguisedWalls()).contains(hidden, door);
		assertThat(maze.getDisguisedBorders(new Position(1, 2))).contains(Border.RIGHT);

		maze.setWall(door, false);

		assertThat(maze.getDisguisedWalls()).contains(hidden).doesNotContain(door);
	}

	@Test
	@DisplayName("sans zone cachée, pas de labyrinthe déguisé")
	void noDisguiseWithoutHiddenCells() {
		var plain = mazeOf(LEVEL.replace("hidden: 2,2 - 2,2", "name: sans cachette"));
		plain.setLevelMap(1, false);

		assertThat(plain.getDisguisedWalls()).isEqualTo(Set.of());
		assertThat(plain.getDisguisedBorders(new Position(1, 2))).isEmpty();
	}
}
