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

import com.kycox.game.tools.Perception;
import com.kycox.game.visibility.VisibilityRule;
import com.kycox.game.client.SnapshotAssembler;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import com.kycox.game.constant.game.GameStatus;
import com.kycox.game.constant.ladybug.LadybugStatus;
import com.kycox.game.constant.level.LevelRendering;
import com.kycox.game.protocol.ServerMessage.CellContent;
import com.kycox.game.protocol.ServerMessage.Frame;
import com.kycox.game.protocol.ServerMessage.RevealedWall;
import com.kycox.game.protocol.ServerMessage.TeamMember;
import com.kycox.game.snapshot.CellSnapshot;
import com.kycox.game.snapshot.DoorSnapshot;
import com.kycox.game.snapshot.GameSnapshot;
import com.kycox.game.snapshot.GhostSnapshot;
import com.kycox.game.snapshot.LadybugSnapshot;
import com.kycox.game.snapshot.MazeSnapshot;
import com.kycox.game.snapshot.ScoreMessageSnapshot;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.tools.Position;

/** En mode lampe, chacun ne reçoit que ce que sa lampe montre (étape W9a). */
class LampFrameTest {
	private static final int WIDTH = 30;
	private final MessageFactory factory = new MessageFactory(false);

	private static Position pixels(int column) {
		return new Position(column * GameMainConstants.BLOCK_SIZE, 0);
	}

	private static GhostSnapshot ghost(String name, int column, boolean computed) {
		return new GhostSnapshot(name, null, pixels(column), new Position(column, 0), pixels(0), null, computed, 1,
		        false, false, false, 2, null, 5, new Position(1, 1));
	}

	/** Un couloir plein de gommes, une porte et un message à chaque bout ; Ladybug à gauche. */
	private static GameSnapshot snapshot(boolean litLamp, Set<Position> hidden) {
		var cells = IntStream.range(0, WIDTH).mapToObj(x -> new CellSnapshot(new Position(x, 0), false, true, false,
		        true, false, true, false, false, false, GameMainConstants.NOFRUITID)).toList();
		var doors = List.of(new DoorSnapshot(new Position(1, 0), 0), new DoorSnapshot(new Position(20, 0), 0));
		var maze = new MazeSnapshot(1, WIDTH, 1, cells, doors, hidden, List.of(), false);
		var ladybug = new LadybugSnapshot("Ladybug", pixels(0), new Position(0, 0), new Position(1, 0), null, 3,
		        false, 1, true, false, 120L);
		var messages = List.of(new ScoreMessageSnapshot(pixels(1), "10", null, 0),
		        new ScoreMessageSnapshot(pixels(20), "200", null, 0));
		return new GameSnapshot(GameStatus.IN_GAME, 2, 150, 1, ladybug,
		        List.of(ghost("Krok", 20, false), ghost("Fizz", 2, true)), maze, litLamp,
		        LevelRendering.LINES_RENDERING, messages, List.of());
	}

	/** Ladybug en colonne 0, Paprika en colonne 15 et Pickle, dans cet état, en colonne 17. */
	private static GameSnapshot team(LadybugStatus pickle) {
		var one = snapshot(true, Set.of());
		return new GameSnapshot(one.status(), one.numLevel(), one.score(), one.nbrPlayers(),
		        List.of(ladybug("Ladybug", 0, LadybugStatus.NORMAL), ladybug("Paprika", 15, LadybugStatus.NORMAL),
		                ladybug("Pickle", 17, pickle)),
		        one.ghosts(), one.maze(), one.litLampMode(), one.levelRendering(), one.scoreMessages(), one.sounds());
	}

	private static LadybugSnapshot ladybug(String name, int column, LadybugStatus status) {
		return new LadybugSnapshot(name, pixels(column), new Position(column, 0), new Position(1, 0), status, 2,
		        false, 1, false, false, 120L);
	}

	private static List<String> ladybugNames(Frame frame) {
		return frame.ladybugs().stream().map(LadybugSnapshot::name).toList();
	}

	@Test
	void theDesktopRebuildsThePhotoItWouldHaveSeen() {
		var source = snapshot(true, Set.of());
		var desktop = new SnapshotAssembler();
		desktop.layout(factory.layout(source));

		var rebuilt = desktop.snapshot(factory.frame(source, "Ladybug"), "Ladybug").orElseThrow();

		assertThat(rebuilt.lives()).isEqualTo(source.lives());
		assertThat(rebuilt.viewpoint().lamps()).containsExactly(pixels(0));
		assertThat(VisibilityRule.of(rebuilt, Perception.STANDARD).observers()).containsExactly(pixels(0));
		assertThat(rebuilt.ladybugs()).isEqualTo(source.ladybugs());
		assertThat(rebuilt.maze().cellAt(new Position(1, 0))).isEqualTo(source.maze().cellAt(new Position(1, 0)));
		// hors de la lampe : la case est là, sa gomme non
		assertThat(rebuilt.maze().cells()).hasSameSizeAs(source.maze().cells());
		assertThat(rebuilt.maze().cellAt(new Position(20, 0)).point()).isFalse();
	}

	/** Sur plusieurs lignes, l'ordre des cases du serveur et du bureau doit être le même. */
	@Test
	void theDesktopPutsEveryCellBackInItsPlace() {
		var cells = IntStream.range(0, 6).mapToObj(index -> new CellSnapshot(new Position(index % 3, index / 3),
		        index % 2 == 0, index < 3, index == 4, index > 2, false, index != 1, index == 5, false, false,
		        GameMainConstants.NOFRUITID)).toList();
		var plain = snapshot(false, Set.of());
		var source = new GameSnapshot(plain.status(), plain.numLevel(), plain.score(), plain.nbrPlayers(),
		        plain.ladybugs(), plain.ghosts(), new MazeSnapshot(1, 3, 2, cells), false, plain.levelRendering(),
		        plain.scoreMessages(), plain.sounds());
		var desktop = new SnapshotAssembler();
		desktop.layout(factory.layout(source));

		var rebuilt = desktop.snapshot(factory.frame(source, "Ladybug"), "Ladybug").orElseThrow();

		// les fantômes diffèrent : le serveur tait leurs secrets
		assertThat(rebuilt.maze().cells()).isEqualTo(source.maze().cells());
		assertThat(rebuilt.ladybugs()).isEqualTo(source.ladybugs());
		assertThat(rebuilt.scoreMessages()).isEqualTo(source.scoreMessages());
		assertThat(rebuilt.lives()).isEqualTo(source.lives());
	}

	@Test
	void theDesktopOnlySeesTheHiddenCellsItsLampReveals() {
		var near = new Position(1, 0);
		var far = new Position(20, 0);
		var plain = snapshot(true, Set.of(near, far));
		// le labyrinthe déguisé : les deux cases cachées y sont des murs
		var disguised = plain.maze().cells().stream()
		        .map(cell -> Set.of(near, far).contains(cell.coordinate()) ? wall(cell.coordinate()) : cell).toList();
		var maze = new MazeSnapshot(1, WIDTH, 1, plain.maze().cells(), plain.maze().doors(), Set.of(near, far),
		        disguised, false);
		var source = new GameSnapshot(plain.status(), plain.numLevel(), plain.score(), plain.nbrPlayers(),
		        plain.ladybugs(), plain.ghosts(), maze, true, plain.levelRendering(), plain.scoreMessages(),
		        plain.sounds());
		var desktop = new SnapshotAssembler();
		desktop.layout(factory.layout(source));
		var frame = factory.frame(source, "Ladybug");

		var rebuilt = desktop.snapshot(frame, "Ladybug").orElseThrow().maze();

		assertThat(rebuilt.cellAt(near).notAccessible()).isFalse();
		assertThat(rebuilt.cellAt(near).borderUp()).isTrue();
		assertThat(rebuilt.cellAt(far).notAccessible()).isTrue();
		assertThat(rebuilt.doors()).isEqualTo(frame.doors()).isNotEmpty();
	}

	private static CellSnapshot wall(Position coordinate) {
		return new CellSnapshot(coordinate, true, true, true, true, true, false, false, false, false,
		        GameMainConstants.NOFRUITID);
	}

	@Test
	void eachLadybugSeesOnlyTheTeammatesInItsOwnLamp() {
		var first = factory.frame(team(LadybugStatus.NORMAL), "Ladybug");
		var second = factory.frame(team(LadybugStatus.NORMAL), "Paprika");

		assertThat(first.lamps()).containsExactly(pixels(0));
		assertThat(ladybugNames(first)).containsExactly("Ladybug");
		assertThat(second.lamps()).containsExactly(pixels(15));
		assertThat(ladybugNames(second)).containsExactly("Paprika", "Pickle");
		assertThat(first.team()).extracting(TeamMember::name).containsExactly("Ladybug", "Paprika", "Pickle");
	}

	@Test
	void aLadybugWithoutLifeWatchesLikeASpectator() {
		var snapshot = team(LadybugStatus.DEAD);

		assertThat(factory.frame(snapshot, "Pickle")).isEqualTo(factory.frame(snapshot, null));
		assertThat(factory.frame(snapshot, null).lamps()).containsExactly(pixels(0), pixels(15), pixels(20));
	}

	private static GameSnapshot lamps() {
		return snapshot(true, Set.of());
	}

	private static List<String> names(Frame frame) {
		return frame.ghosts().stream().map(GhostSnapshot::name).toList();
	}

	@Test
	void theVeilDependsOnTheLampMode() {
		assertThat(factory.isVeiled(lamps())).isTrue();
		assertThat(factory.isVeiled(snapshot(false, Set.of()))).isFalse();
		assertThat(factory.frame(snapshot(false, Set.of()), "Ladybug").lamps()).isEmpty();
	}

	@Test
	void ladybugReceivesOnlyWhatHerLampShows() {
		var frame = factory.frame(lamps(), "Ladybug");

		assertThat(frame.lamps()).containsExactly(pixels(0));
		assertThat(frame.ladybugs()).extracting(LadybugSnapshot::name).containsExactly("Ladybug");
		assertThat(names(frame)).containsExactly("Fizz");
		// les vies des seuls fantômes de joueurs s'affichent, même hors de la lampe
		var played = lamps().ghosts().stream().filter(GhostSnapshot::countsLives).map(GhostSnapshot::name).toList();
		assertThat(played).hasSize(1);
		assertThat(frame.ghostLives()).extracting(life -> life.name()).containsExactlyElementsOf(played);
		assertThat(frame.contents()).extracting(content -> content.coordinate().x()).containsExactly(0, 1, 2, 3, 4);
		assertThat(frame.doors()).extracting(DoorSnapshot::cell).containsExactly(new Position(1, 0));
		assertThat(frame.scoreMessages()).extracting(ScoreMessageSnapshot::value).containsExactly("10");
		assertThat(frame.ghosts()).allSatisfy(ghost -> {
			assertThat(ghost.target()).isNull();
			assertThat(ghost.moveStyle()).isNull();
			assertThat(ghost.maximumAttackDist()).isZero();
		});
	}

	@Test
	void aHumanGhostNeverLearnsWhereADistantLadybugIs() {
		var frame = factory.frame(lamps(), "Krok");

		assertThat(frame.lamps()).containsExactly(pixels(20));
		assertThat(frame.ladybugs()).isEmpty();
		assertThat(frame.team()).extracting(TeamMember::leftLifes).containsExactly(3);
		assertThat(names(frame)).containsExactly("Krok");
		assertThat(frame.contents()).extracting(CellContent::coordinate).contains(new Position(20, 0))
		        .doesNotContain(new Position(0, 0));
	}

	@Test
	void aSpectatorOrAnEliminatedGhostReceivesEverything() {
		var spectator = factory.frame(lamps(), null);

		assertThat(spectator.lamps()).containsExactly(pixels(0), pixels(20));
		assertThat(spectator.ladybugs()).hasSize(1);
		assertThat(names(spectator)).containsExactly("Krok", "Fizz");
		assertThat(spectator.contents()).hasSize(WIDTH);
		assertThat(spectator.ghosts()).allSatisfy(ghost -> assertThat(ghost.target()).isNotNull());
		assertThat(factory.frame(lamps(), "Fizz")).isEqualTo(spectator);
		assertThat(factory.frame(lamps(), "Inconnu")).isEqualTo(spectator);
	}

	@Test
	void aZoneRevealedFarAwayStaysSecret() {
		var hidden = IntStream.range(19, WIDTH).mapToObj(x -> new Position(x, 0))
		        .collect(Collectors.toSet());
		var snapshot = snapshot(true, hidden);

		assertThat(factory.frame(snapshot, null).revealedCells()).isNotEmpty();
		assertThat(factory.frame(snapshot, null).revealedWalls()).isNotEmpty();
		var ladybug = factory.frame(snapshot, "Ladybug");
		assertThat(ladybug.revealedCells()).isEmpty();
		assertThat(ladybug.revealedWalls()).extracting(RevealedWall::coordinate).isEmpty();
		assertThat(factory.frame(snapshot, "Krok").revealedCells()).isNotEmpty();
	}

	@Test
	void theDebugServerKeepsTheGhostSecrets() {
		var frame = new MessageFactory(true).frame(lamps(), "Ladybug");

		assertThat(frame.ghosts()).allSatisfy(ghost -> assertThat(ghost.target()).isNotNull());
	}
}
