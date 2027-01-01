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

import static com.kycox.game.tools.GameMainConstants.BLOCK_SIZE;
import static com.kycox.game.tools.GameMainConstants.NOFRUITID;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import com.kycox.game.constant.game.GameStatus;
import com.kycox.game.constant.ghost.GhostStatus;
import com.kycox.game.constant.ladybug.LadybugStatus;
import com.kycox.game.engine.message.LadybugMessagesBundle;
import com.kycox.game.presentation.HiddenZoneView;
import com.kycox.game.presentation.MazeOutline;
import com.kycox.game.presentation.WallStroke;
import com.kycox.game.presentation.WallStrokes;
import com.kycox.game.snapshot.CellSnapshot;
import com.kycox.game.snapshot.GameSnapshot;
import com.kycox.game.snapshot.GhostSnapshot;
import com.kycox.game.snapshot.LadybugSnapshot;
import com.kycox.game.snapshot.MazeSnapshot;
import com.kycox.game.tools.Perception;
import com.kycox.game.tools.Position;
import com.kycox.game.visibility.VisibilityRule;

/** Range ce qu'il y a à montrer en calques (porté de {@code scene.ts}). */
final class SceneBuilder {
	private static final Dot GUM = new Dot(0, 0, 5.5f, 0xffc828);
	private static final Dot MEGA_GUM = new Dot(0, 0, 8, 0xffc323);
	private static final Dot REVIVER = new Dot(0, 0, 6.5f, 0x80ffff);
	private static final Dot TELEPORTATION = new Dot(0, 0, 5, 0xffffff);
	private static final float PROTECTED_ALPHA = 0.3f;
	/** Les écrans où Ladybug n'est pas dessinée. */
	private static final Set<GameStatus> WITHOUT_LADYBUG = Set.of(GameStatus.PROGRAM_START,
	        GameStatus.PROGRAM_STARTING, GameStatus.PROGRAM_PRESENTATION_START, GameStatus.PROGRAM_PRESENTATION,
	        GameStatus.PROGRAM_ASK_KEEP_PREVIOUS_GAME_LEVEL, GameStatus.PROGRAM_LOBBY, GameStatus.GAME_ENDING,
	        GameStatus.GAME_END, GameStatus.GAME_WON, GameStatus.GAME_WINNING, GameStatus.LEVEL_ENDING);

	private final HudTexts hud;
	private WallsKey wallsKey;
	private List<WallStroke> walls = List.of();

	/** Les murs ne sont recalculés que si le labyrinthe ou les cases révélées changent. */
	private record WallsKey(int layoutVersion, List<CellSnapshot> shownCells) {
	}

	SceneBuilder(LadybugMessagesBundle messages) {
		this.hud = new HudTexts(messages);
	}

	Scene build(Motion motion, Animation animation, long nowNanos) {
		var snapshot = motion.target();
		var maze = snapshot.maze();
		var view = new HiddenZoneView(maze, VisibilityRule.of(snapshot, Perception.STANDARD));
		var cells = shownCells(maze, view);
		var content = contentCells(view);
		var width = maze.nbrBlocksByLine() * BLOCK_SIZE;
		var height = maze.nbrLines() * BLOCK_SIZE;
		var doors = new DoorFaces(cells, maze.nbrBlocksByLine(), maze.nbrLines()).of(view.doors(), animation.pulse());
		var pictures = new ArrayList<Picture>(fruits(content));
		pictures.addAll(ladybugs(motion, animation, nowNanos));
		pictures.addAll(ghosts(view, motion, animation, nowNanos));
		return new Scene(width, height, wallsOf(maze, cells), teleportations(content), doors, dots(content), pictures,
		        hud.of(snapshot, width, height));
	}

	/** La même scène, le message du milieu remplacé par celui de la pause. */
	Scene paused(Scene scene) {
		return withLabels(scene, hud.paused(scene.labels(), scene.width(), scene.height()));
	}

	/** La même scène avant la première partie, qui invite à la commencer. */
	Scene welcome(Scene scene) {
		return withLabels(scene, hud.welcome(scene.labels(), scene.width(), scene.height()));
	}

	private static Scene withLabels(Scene scene, List<Label> labels) {
		return new Scene(scene.width(), scene.height(), scene.walls(), scene.floor(), scene.doors(), scene.dots(),
		        scene.pictures(), labels);
	}

	/** Le labyrinthe déguisé, corrigé par les vraies cases des zones révélées et de leur entourage. */
	private static List<CellSnapshot> shownCells(MazeSnapshot maze, HiddenZoneView view) {
		var cells = new ArrayList<>(maze.disguised().cells());
		var revealed = new ArrayList<>(view.cellsAroundRevealed());
		revealed.addAll(view.revealedCells());
		revealed.forEach(cell -> cells
		        .set(cell.coordinate().y() * maze.nbrBlocksByLine() + cell.coordinate().x(), cell));
		return cells;
	}

	private static List<CellSnapshot> contentCells(HiddenZoneView view) {
		var cells = new ArrayList<>(view.cellsInTheOpen());
		cells.addAll(view.revealedCells());
		return cells;
	}

	/** Les images au sol des téléporteurs. */
	private static List<Picture> teleportations(List<CellSnapshot> content) {
		return content.stream().filter(CellSnapshot::teleportation).map(cell -> {
			var centre = centreOf(cell.coordinate());
			return new Picture(ImagePaths.TELEPORTATION, centre.x(), centre.y(), 1);
		}).toList();
	}

	/** Les repères (téléporteurs, points de résurrection) puis les gommes, hors des zones que personne ne voit. */
	private static List<Dot> dots(List<CellSnapshot> content) {
		var dots = new ArrayList<Dot>();
		for (var cell : content) {
			if (cell.teleportation()) {
				dots.add(centred(TELEPORTATION, cell.coordinate()));
			}
			if (cell.ghostReviver()) {
				dots.add(centred(REVIVER, cell.coordinate()));
			}
		}
		content.stream().filter(CellSnapshot::point)
		        .forEach(cell -> dots.add(centred(cell.megaPoint() ? MEGA_GUM : GUM, cell.coordinate())));
		return dots;
	}

	private List<WallStroke> wallsOf(MazeSnapshot maze, List<CellSnapshot> cells) {
		var key = new WallsKey(maze.layoutVersion(), cells);
		if (!key.equals(wallsKey)) {
			var shown = new MazeSnapshot(maze.layoutVersion(), maze.nbrBlocksByLine(), maze.nbrLines(), cells);
			var outline = new MazeOutline().of(shown);
			walls = cells.stream().flatMap(cell -> WallStrokes
			        .of(outline, cell.coordinate().x() * BLOCK_SIZE, cell.coordinate().y() * BLOCK_SIZE).stream())
			        .toList();
			wallsKey = key;
		}
		return walls;
	}

	private static List<Picture> fruits(List<CellSnapshot> cells) {
		return cells.stream().filter(cell -> cell.idRefFruit() != NOFRUITID).map(cell -> {
			var centre = centreOf(cell.coordinate());
			return new Picture(ImagePaths.fruit(cell.idRefFruit()), centre.x(), centre.y(), 1);
		}).toList();
	}

	private static List<Picture> ladybugs(Motion motion, Animation animation, long nowNanos) {
		var snapshot = motion.target();
		if (WITHOUT_LADYBUG.contains(snapshot.status())) {
			return List.of();
		}
		return snapshot.ladybugs().stream()
		        .filter(ladybug -> ladybug.status() != LadybugStatus.DEAD
		                && animation.ladybugPoses().containsKey(ladybug.name()))
		        .map(ladybug -> ladybug(ladybug, motion.at(Motion.ladybugKey(ladybug.name()), nowNanos), animation))
		        .toList();
	}

	private static Picture ladybug(LadybugSnapshot ladybug, Point corner, Animation animation) {
		var path = ImagePaths.ladybug(ladybug.color(), animation.ladybugPoses().get(ladybug.name()),
		        ladybug.viewDirection());
		var alpha = ladybug.protectedFromGhosts() && animation.offBeat() ? PROTECTED_ALPHA : 1;
		return new Picture(path, corner.x() + BLOCK_SIZE / 2f, corner.y() + BLOCK_SIZE / 2f, alpha);
	}

	private static List<Picture> ghosts(HiddenZoneView view, Motion motion, Animation animation, long nowNanos) {
		return view.shownGhosts(motion.target().ghosts()).stream()
		        .flatMap(ghost -> ghost(ghost, motion.at(ghost.name(), nowNanos), animation.offBeat()).stream())
		        .toList();
	}

	/** Corps, yeux et chapeau ; d'un fantôme mangé il ne reste que les yeux et le chapeau. */
	private static List<Picture> ghost(GhostSnapshot ghost, Point corner, boolean offBeat) {
		var x = corner.x() + BLOCK_SIZE / 2f;
		var y = corner.y() + BLOCK_SIZE / 2f;
		var paths = new ArrayList<String>();
		if (ghost.status() != GhostStatus.DYING) {
			paths.add(bodyOf(ghost, offBeat));
		}
		paths.add(ImagePaths.eyes(ghost.direction()));
		paths.add(ImagePaths.HAT);
		return paths.stream().map(path -> new Picture(path, x, y, 1)).toList();
	}

	private static String bodyOf(GhostSnapshot ghost, boolean offBeat) {
		if (ghost.status() == GhostStatus.SCARED || ghost.status() == GhostStatus.FLASH && offBeat) {
			return ghost.camouflage() ? ImagePaths.GREY_CAMOUFLAGE : ImagePaths.GREY;
		}
		return ghost.camouflage() ? ImagePaths.CAMOUFLAGE : ImagePaths.ghost(ghost.color());
	}

	private static Dot centred(Dot model, Position cell) {
		var centre = centreOf(cell);
		return new Dot(centre.x(), centre.y(), model.radius(), model.color());
	}

	private static Point centreOf(Position cell) {
		return new Point(cell.x() * BLOCK_SIZE + BLOCK_SIZE / 2f, cell.y() * BLOCK_SIZE + BLOCK_SIZE / 2f);
	}
}
