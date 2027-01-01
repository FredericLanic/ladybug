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
package com.kycox.game.libgdx.scene;

import static com.kycox.game.libgdx.scene.Snapshots.cell;
import static com.kycox.game.libgdx.scene.Snapshots.ghost;
import static com.kycox.game.libgdx.scene.Snapshots.inGame;
import static com.kycox.game.libgdx.scene.Snapshots.ladybug;
import static com.kycox.game.libgdx.scene.Snapshots.pixels;
import static com.kycox.game.tools.GameMainConstants.NOFRUITID;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.constant.game.GameStatus;
import com.kycox.game.constant.ghost.GhostStatus;
import com.kycox.game.constant.ladybug.LadybugStatus;
import com.kycox.game.libgdx.BundleMessages;
import com.kycox.game.presentation.WallStroke;
import com.kycox.game.snapshot.CellSnapshot;
import com.kycox.game.snapshot.GameSnapshot;
import com.kycox.game.snapshot.MazeSnapshot;
import com.kycox.game.snapshot.OpeningStep;
import com.kycox.game.tools.Position;

class SceneBuilderTest {
	private final SceneBuilder builder = new SceneBuilder(new BundleMessages(Locale.FRANCE));
	private final Poses poses = new Poses();

	private Scene build(GameSnapshot snapshot, long millis) {
		var motion = new Motion();
		motion.receive(snapshot, 0);
		return builder.build(motion, poses.at(snapshot.ladybugs(), millis), 0);
	}

	private static List<String> paths(Scene scene) {
		return scene.pictures().stream().map(Picture::path).toList();
	}

	@Test
	@DisplayName("la gomme posée sur une téléportation reste visible : son image est au sol")
	void theGumOnATeleportationStaysVisible() {
		var maze = Snapshots.maze(List.of(cell(0, true, true, NOFRUITID), cell(1, false, false, 0),
		        cell(2, false, false, NOFRUITID), cell(3, false, false, NOFRUITID), cell(4, false, false, NOFRUITID)));

		var scene = build(Snapshots.snapshot(GameStatus.IN_GAME, maze, ladybug(pixels(2)), List.of()), 0);

		assertThat(scene.floor()).extracting(Picture::path).containsExactly("images/Teleportation.png");
		assertThat(scene.dots()).extracting(Dot::radius).containsExactly(5f, 5.5f);
		assertThat(paths(scene)).containsExactly("images/fruits/cherry.png", "ladybug/blue/ladybug-right.png");
		assertThat(scene.width()).isEqualTo(240);
		assertThat(scene.walls()).isNotEmpty();
	}

	@Test
	@DisplayName("chaque case porte ses murs à sa place")
	void everyCellDrawsItsWallsWhereItIs() {
		var walls = build(inGame(ladybug(pixels(0))), 0).walls();

		// la quatrième case du couloir : son mur du haut va de 144 à 192 pixels
		assertThat(walls).contains(new WallStroke.Line(144, 0, 192, 0),
		        new WallStroke.Line(144, 48, 192, 48));
	}

	@Test
	@DisplayName("un fantôme effrayé est gris ; mangé, il ne reste que ses yeux et son chapeau")
	void scaredAndEatenGhosts() {
		assertThat(paths(build(inGame(ladybug(pixels(0)), ghost(pixels(3), GhostStatus.SCARED, false)), 0)))
		        .contains("images/ghosts/color/grey.png");
		assertThat(paths(build(inGame(ladybug(pixels(0)), ghost(pixels(3), GhostStatus.SCARED, true)), 0)))
		        .contains("images/ghosts/color/greyCamouflage.png");
		assertThat(paths(build(inGame(ladybug(pixels(0)), ghost(pixels(3), GhostStatus.NORMAL, true)), 0)))
		        .contains("images/ghosts/color/camouflage.png");
		assertThat(paths(build(inGame(ladybug(pixels(0)), ghost(pixels(3), GhostStatus.DYING, false)), 0)))
		        .hasSize(3).contains("images/ghosts/hat/Hat.png");
	}

	@Test
	@DisplayName("un fantôme qui clignote alterne gris et couleur")
	void aFlashingGhostAlternates() {
		var snapshot = inGame(ladybug(pixels(0)), ghost(pixels(3), GhostStatus.FLASH, false));

		assertThat(paths(build(snapshot, 0))).contains("images/ghosts/color/red.png");
		assertThat(paths(build(snapshot, Poses.POSE_MS))).contains("images/ghosts/color/grey.png");
	}

	@Test
	@DisplayName("protégée, Ladybug est estompée un temps sur deux ; morte, elle n'est plus là")
	void protectedAndDeadLadybug() {
		var safe = inGame(ladybug(pixels(0), LadybugStatus.NORMAL, true));

		assertThat(build(safe, 0).pictures()).extracting(Picture::alpha).containsExactly(1f);
		assertThat(build(safe, Poses.POSE_MS).pictures()).extracting(Picture::alpha).containsExactly(0.3f);
		assertThat(build(inGame(ladybug(pixels(0), LadybugStatus.DEAD, false)), 0).pictures()).isEmpty();
		assertThat(build(Snapshots.snapshot(GameStatus.GAME_END, Snapshots.maze(Snapshots.corridor()),
		        ladybug(pixels(0)), List.of()), 0).pictures()).isEmpty();
	}

	@Test
	@DisplayName("une zone cachée reste un mur, et son fantôme ne se voit pas")
	void aHiddenZoneStaysAWall() {
		var cells = Snapshots.corridor();
		var disguised = cells.stream().map(c -> c.coordinate().x() < 3 ? c
		        : new CellSnapshot(c.coordinate(), true, true, true, true, true, false, false, false, false,
		                NOFRUITID))
		        .toList();
		var maze = new MazeSnapshot(1, 5, 1, cells, List.of(), Set.of(new Position(3, 0), new Position(4, 0)),
		        disguised, false);
		var snapshot = Snapshots.snapshot(GameStatus.IN_GAME, maze, ladybug(pixels(0)),
		        List.of(ghost(pixels(4), GhostStatus.NORMAL, false)));

		assertThat(paths(build(snapshot, 0))).containsExactly("ladybug/blue/ladybug-right.png");
	}

	@Test
	@DisplayName("le bandeau dit le niveau, le score et les vies")
	void theBannerShowsLevelScoreAndLives() {
		assertThat(build(inGame(ladybug(pixels(0))), 0).labels()).extracting(Label::text)
		        .containsExactly("Niveau 1     Score 10     Vies 3");
	}

	@Test
	@DisplayName("au départ, le niveau, prêt, puis le décompte ; à la fin, le résultat")
	void messagesInTheMiddle() {
		for (var step : OpeningStep.values()) {
			var expected = List.of("Niveau 1", "Prêt ?", "3", "2", "1", "");
			var texts = build(Snapshots.opening(step), 0).labels().stream().skip(1).map(Label::text).toList();
			assertThat(String.join("", texts)).isEqualTo(expected.get(step.ordinal()));
		}
		assertThat(message(GameStatus.GAME_WON)).isEqualTo("Gagné !");
		assertThat(message(GameStatus.GAME_END)).isEqualTo("Partie terminée");
		assertThat(message(GameStatus.PROGRAM_PRESENTATION)).isEqualTo("Touchez ou Entrée pour rejouer");
	}

	@Test
	@DisplayName("les messages sont blancs, ceux du départ plus grands que les annonces")
	void messagesAreSizedAsOnTheWebPage() {
		var opening = build(Snapshots.opening(OpeningStep.THREE), 0);
		var announcement = build(Snapshots.snapshot(GameStatus.GAME_END, Snapshots.maze(Snapshots.corridor()),
		        ladybug(pixels(0)), List.of()), 0);

		var countdown = opening.labels().get(1);
		assertThat(countdown.color()).isEqualTo(0xffffff);
		assertThat(countdown.size()).isEqualTo(new TextSize(opening.height() * 0.10f, opening.width() * 0.95f));
		assertThat(announcement.labels().get(1).size().em()).isEqualTo(announcement.height() * 0.06f);
		assertThat(opening.labels().get(0).size().em()).isEqualTo(21);
	}

	private String message(GameStatus status) {
		var snapshot = Snapshots.snapshot(status, Snapshots.maze(Snapshots.corridor()), ladybug(pixels(0)), List.of());
		return build(snapshot, 0).labels().get(1).text();
	}
}
