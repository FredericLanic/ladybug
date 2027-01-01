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
package com.kycox.game.engine.view;

import com.kycox.game.body.ladybug.LadybugColor;
import com.kycox.game.engine.controller.ClientMode;
import com.kycox.game.engine.controller.LocalRoom;
import com.kycox.game.menu.DesktopMenu;
import com.kycox.game.menu.MenuActions;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.body.ghost.Ghost.MoveStyle;
import com.kycox.game.body.ghost.GhostColor;
import com.kycox.game.constant.ghost.GhostStatus;
import com.kycox.game.constant.level.LevelRendering;
import com.kycox.game.constant.ladybug.LadybugStatus;
import com.kycox.game.engine.controller.KeyboardController;
import com.kycox.game.engine.message.LadybugMessagesBundle;
import com.kycox.game.engine.view.fps.FpsMinimap;
import com.kycox.game.engine.event.EventGameModel;
import com.kycox.game.engine.view.ghost.GhostPalette;
import com.kycox.game.engine.view.ghost.GhostView;
import com.kycox.game.engine.view.ladybug.LadybugDyingView;
import com.kycox.game.engine.view.ladybug.LadybugView;
import com.kycox.game.engine.view.map.LampVeil;
import com.kycox.game.engine.view.map.MazeTheme;
import com.kycox.game.engine.view.map.ScreenBlockView;
import com.kycox.game.preferences.LocalPreferences;
import com.kycox.game.snapshot.GameSnapshot;
import com.kycox.game.snapshot.GhostSnapshot;
import com.kycox.game.snapshot.LadybugSnapshot;
import com.kycox.game.testutil.Mazes;
import com.kycox.game.testutil.Snapshots;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.tools.Position;

/**
 * La bascule vers la vue à la première personne (prototype FPS) : en pleine partie et
 * touche F8 activée, {@link CentralView} dessine les murs vus des yeux de Ladybug au lieu
 * de la vue du dessus, et la caméra suit la direction de Ladybug.
 */
class CentralViewFirstPersonTest {
	private static final int SIZE = 200;
	private static final int BLOCK = GameMainConstants.BLOCK_SIZE;

	private ScreenBlockView screenBlockView;
	private LocalPreferences preferences;
	private CentralView view;

	@BeforeEach
	void createView() {
		screenBlockView = mock(ScreenBlockView.class);
		preferences = new LocalPreferences();
		view = new CentralView(mock(GhostView.class), mock(KeyboardController.class), mock(LadybugDyingView.class),
		        mock(LadybugView.class), screenBlockView,
		        mock(LadybugMessagesBundle.class, call -> call.getMethod().getReturnType() == String.class ? "x" : null),
		        preferences, MazeTheme.defaults(), mock(LampVeil.class),
		        new DesktopMenu(mock(MenuActions.class), 30), mock(LocalRoom.class), mock(ClientMode.class));
		view.setSize(SIZE, SIZE);
	}

	/** Ladybug au centre d'une pièce de 5 × 5 cases, qui regarde dans la direction donnée. */
	private BufferedImage paint(Position viewDirection) {
		return paint(viewDirection, List.of());
	}

	/** Comme {@link #paint(Position)}, avec ces fantômes dans la partie. */
	private BufferedImage paint(Position viewDirection, List<GhostSnapshot> ghosts) {
		var ladybug = new LadybugSnapshot("Ladybug", new Position(2 * BLOCK, 2 * BLOCK), new Position(2, 2),
		        viewDirection, LadybugStatus.NORMAL, 3, false, 0, false, false, 0);
		var base = Snapshots.inGame(ladybug, ghosts);
		var snapshot = new GameSnapshot(base.status(), base.numLevel(), base.score(), base.nbrPlayers(), ladybug,
		        base.ghosts(), Mazes.emptyRoom(5), false, LevelRendering.LINES_RENDERING, base.scoreMessages(),
		        base.sounds());
		view.onApplicationEvent(new EventGameModel(new Object(), snapshot));
		var image = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_RGB);
		var graphics = image.createGraphics();
		view.paintComponent(graphics);
		graphics.dispose();
		return image;
	}

	@Test
	@DisplayName("vue FPS éteinte : la vue du dessus est dessinée")
	void fpsOffDrawsTheTopView() {
		paint(GameMainConstants.POINT_RIGHT);

		verify(screenBlockView).displayWholeMaze(any(), any(), any());
	}

	@Test
	@DisplayName("vue FPS allumée : le mur est dessiné au centre")
	void fpsOnDrawsTheWallInTheMiddle() {
		preferences.toggleFpsView();

		var image = paint(GameMainConstants.POINT_RIGHT);

		var center = new Color(image.getRGB(SIZE / 2, SIZE / 2));
		assertThat(center.getBlue()).isGreaterThan(center.getRed());
	}

	/** L'échelle du dessin des murs quand la vue est dessinée : 1 pour la vue du dessus, moins pour le plan. */
	private double mazeDrawingScale() {
		var scale = new double[] { Double.NaN };
		org.mockito.Mockito.doAnswer(call -> {
			scale[0] = ((Graphics2D) call.getArgument(0)).getTransform().getScaleX();
			return null;
		}).when(screenBlockView).displayWholeMaze(any(), any(), any());
		paint(GameMainConstants.POINT_RIGHT);
		return scale[0];
	}

	@Test
	@DisplayName("vue FPS allumée : le labyrinthe n'est dessiné qu'en petit, comme plan")
	void fpsOnDrawsTheMazeOnlyAsAReducedMap() {
		preferences.toggleFpsView();

		assertThat(mazeDrawingScale()).isLessThan(0.5);
		verify(screenBlockView, times(1)).displayWholeMaze(any(), any(), any());
	}

	@Test
	@DisplayName("vue FPS éteinte : le labyrinthe est dessiné à sa taille normale")
	void fpsOffDrawsTheMazeAtFullSize() {
		assertThat(mazeDrawingScale()).isEqualTo(1.0);
	}

	/**
	 * Pixel du plan pour le centre de la case (x, y) : la pièce de 5 × 5 cases (240 px) est réduite à
	 * 56 px (28 % de 200), avec une marge de 12 px en haut à droite.
	 */
	private static int mapPixelX(int cellX) {
		return (int) (200 - 12 - 56 + (cellX + 0.5) * BLOCK * 56 / 240.0);
	}

	private static int mapPixelY(int cellY) {
		return (int) (12 + (cellY + 0.5) * BLOCK * 56 / 240.0);
	}

	@Test
	@DisplayName("le plan montre Ladybug, en bleu, à sa case dans le coin en haut à droite")
	void mapShowsLadybugInBlue() {
		preferences.toggleFpsView();

		var image = paint(GameMainConstants.POINT_RIGHT);

		assertThat(new Color(image.getRGB(mapPixelX(2), mapPixelY(2)))).isEqualTo(FpsMinimap.LADYBUG_COLOR);
	}

	@Test
	@DisplayName("le plan ne dessine plus de trait pour la direction de Ladybug")
	void mapHasNoDirectionLine() {
		preferences.toggleFpsView();

		var image = paint(GameMainConstants.POINT_RIGHT);

		// à droite du disque de Ladybug, là où se trouvait le trait rouge
		assertThat(new Color(image.getRGB(mapPixelX(2) + 6, mapPixelY(2)))).isNotEqualTo(GhostPalette.of(GhostColor.RED));
	}

	@Test
	@DisplayName("le plan montre chaque fantôme visible par un disque de sa couleur")
	void mapShowsGhostsAsColouredDiscs() {
		preferences.toggleFpsView();
		var ghost = new GhostSnapshot("Krok", GhostColor.RED, new Position(BLOCK, BLOCK), new Position(1, 1),
		        GameMainConstants.POINT_ZERO, GhostStatus.NORMAL, true, 3, false, false, false, 0, MoveStyle.MOVE_DEFAULT,
		        0, null);

		var image = paint(GameMainConstants.POINT_RIGHT, List.of(ghost));

		assertThat(new Color(image.getRGB(mapPixelX(1), mapPixelY(1)))).isEqualTo(GhostPalette.of(GhostColor.RED));
	}

	@Test
	@DisplayName("sur le plan, un fantôme effrayé est blanc")
	void mapShowsScaredGhostsInWhite() {
		preferences.toggleFpsView();
		var scared = new GhostSnapshot("Krok", GhostColor.RED, new Position(BLOCK, BLOCK), new Position(1, 1),
		        GameMainConstants.POINT_ZERO, GhostStatus.SCARED, true, 3, false, false, false, 0, MoveStyle.MOVE_DEFAULT,
		        0, null);

		var image = paint(GameMainConstants.POINT_RIGHT, List.of(scared));

		assertThat(new Color(image.getRGB(mapPixelX(1), mapPixelY(1)))).isEqualTo(Color.WHITE);
	}

	@Test
	@DisplayName("la caméra prend la direction de Ladybug")
	void cameraFollowsLadybugDirection() {
		preferences.toggleFpsView();

		paint(GameMainConstants.POINT_LEFT);

		assertThat(preferences.getFpsHeading()).isEqualTo(GameMainConstants.POINT_LEFT);
	}

	/** Deux Ladybug : le premier à la case (1, 1), le second à la case (3, 3). */
	private BufferedImage paintTwoLadybugs(boolean firstIsHuman) {
		var photo = Snapshots.inGame(ladybugAt("Ladybug", 1, firstIsHuman), List.of());
		var snapshot = new GameSnapshot(photo.status(), photo.numLevel(), photo.score(), photo.nbrPlayers(),
		        List.of(ladybugAt("Ladybug", 1, firstIsHuman), ladybugAt("Pickle", 3, true)), List.of(),
		        Mazes.emptyRoom(5), false, LevelRendering.LINES_RENDERING, photo.scoreMessages(), photo.sounds());
		view.onApplicationEvent(new EventGameModel(new Object(), snapshot));
		var image = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_RGB);
		var graphics = image.createGraphics();
		view.paintComponent(graphics);
		graphics.dispose();
		return image;
	}

	private static LadybugSnapshot ladybugAt(String name, int cell, boolean human) {
		return new LadybugSnapshot(name, LadybugColor.BLUE, new Position(cell * BLOCK, cell * BLOCK),
		        new Position(cell, cell), GameMainConstants.POINT_RIGHT, LadybugStatus.NORMAL, 3, false, 0, false,
		        false, 0, false, human);
	}

	@Test
	@DisplayName("le plan suit le Ladybug du joueur, même s'il n'est pas le premier")
	void mapFollowsTheHumanLadybug() {
		preferences.toggleFpsView();

		var image = paintTwoLadybugs(false);

		assertThat(new Color(image.getRGB(mapPixelX(3), mapPixelY(3)))).isEqualTo(FpsMinimap.LADYBUG_COLOR);
	}

	@Test
	@DisplayName("un joueur seul sur un fantôme a aussi la première personne : la caméra prend sa direction")
	void aLoneGhostPlayerHasTheFirstPersonView() {
		preferences.toggleFpsView();
		var ladybug = ladybugAt("Ladybug", 1, false);
		var ghost = new GhostSnapshot("Krok", GhostColor.RED, new Position(3 * BLOCK, 3 * BLOCK), new Position(3, 3),
		        GameMainConstants.POINT_LEFT, GhostStatus.NORMAL, false, 3, false, false, false, 0, MoveStyle.MOVE_DEFAULT,
		        0, null);
		var photo = Snapshots.inGame(ladybug, List.of(ghost));
		var snapshot = new GameSnapshot(photo.status(), photo.numLevel(), photo.score(), photo.nbrPlayers(),
		        List.of(ladybug), List.of(ghost), Mazes.emptyRoom(5), false, LevelRendering.LINES_RENDERING,
		        photo.scoreMessages(), photo.sounds());
		view.onApplicationEvent(new EventGameModel(new Object(), snapshot));
		var image = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_RGB);
		var graphics = image.createGraphics();
		view.paintComponent(graphics);
		graphics.dispose();

		assertThat(preferences.getFpsHeading()).isEqualTo(GameMainConstants.POINT_LEFT);
		assertThat(new Color(image.getRGB(mapPixelX(1), mapPixelY(1)))).isNotEqualTo(FpsMinimap.LADYBUG_COLOR);
	}

	@Test
	@DisplayName("à deux joueurs, F8 ne change rien : la vue du dessus reste")
	void twoPlayersStayInTheTopView() {
		preferences.toggleFpsView();

		var scale = new double[1];
		org.mockito.Mockito.doAnswer(call -> {
			scale[0] = ((Graphics2D) call.getArgument(0)).getTransform().getScaleX();
			return null;
		}).when(screenBlockView).displayWholeMaze(any(), any(), any());

		paintTwoLadybugs(true);

		assertThat(scale[0]).isEqualTo(1.0);
	}
}
