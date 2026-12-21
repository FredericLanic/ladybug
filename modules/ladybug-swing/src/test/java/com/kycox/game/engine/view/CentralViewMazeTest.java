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

import com.kycox.game.engine.controller.ClientMode;
import com.kycox.game.engine.controller.LocalRoom;
import com.kycox.game.menu.DesktopMenu;
import com.kycox.game.menu.MenuActions;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.awt.image.BufferedImage;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.constant.level.LevelRendering;
import com.kycox.game.engine.controller.KeyboardController;
import com.kycox.game.engine.message.LadybugMessagesBundle;
import com.kycox.game.engine.event.EventGameModel;
import com.kycox.game.engine.view.ghost.GhostView;
import com.kycox.game.engine.view.ladybug.LadybugDyingView;
import com.kycox.game.engine.view.ladybug.LadybugView;
import com.kycox.game.engine.view.map.LampVeil;
import com.kycox.game.engine.view.map.MazeTheme;
import com.kycox.game.engine.view.map.ScreenBlockView;
import com.kycox.game.preferences.LocalPreferences;
import com.kycox.game.snapshot.CellSnapshot;
import com.kycox.game.snapshot.GameSnapshot;
import com.kycox.game.snapshot.LadybugSnapshot;
import com.kycox.game.snapshot.MazeSnapshot;
import com.kycox.game.testutil.Snapshots;
import com.kycox.game.tools.Position;

/**
 * Le dessin du labyrinthe par {@link CentralView} (7E-2 et 7E-3) : l'image des
 * murs en temps normal, le dessin case par case doré pendant l'effet « vie
 * gagnée », et le voile du mode lampe seulement quand la lampe est allumée.
 */
class CentralViewMazeTest {
	private ScreenBlockView screenBlockView;
	private LampVeil lampVeil;
	private CentralView view;

	@BeforeEach
	void createView() {
		screenBlockView = mock(ScreenBlockView.class);
		lampVeil = mock(LampVeil.class);
		view = new CentralView(mock(GhostView.class), mock(KeyboardController.class), mock(LadybugDyingView.class),
		        mock(LadybugView.class), screenBlockView, mock(LadybugMessagesBundle.class, call -> call.getMethod().getReturnType() == String.class ? "x" : null),
		        new LocalPreferences(),
		        MazeTheme.defaults(), lampVeil,
		        new DesktopMenu(mock(MenuActions.class), 30, 4), mock(LocalRoom.class), mock(ClientMode.class));
		view.setSize(200, 200);
	}

	/** Un labyrinthe de 2 × 2 cases. */
	private static MazeSnapshot maze() {
		var cell = new CellSnapshot(new Position(0, 0), false, false, false, false, false, false, false, false,
		        false, -1);
		return new MazeSnapshot(1, 2, 2, List.of(cell, cell, cell, cell));
	}

	private void paint(LadybugSnapshot ladybug, boolean lamp) {
		var base = Snapshots.inGame(ladybug, List.of());
		var snapshot = new GameSnapshot(base.status(), base.numLevel(), base.score(), base.nbrPlayers(), ladybug,
		        base.ghosts(), maze(), lamp, LevelRendering.LINES_RENDERING, base.scoreMessages(), base.sounds());
		view.onApplicationEvent(new EventGameModel(new Object(), snapshot));
		var graphics = new BufferedImage(200, 200, BufferedImage.TYPE_INT_RGB).createGraphics();
		view.paintComponent(graphics);
		graphics.dispose();
	}

	@Test
	@DisplayName("sans lampe, le labyrinthe est dessiné d'un coup et sans voile")
	void noLampMeansNoVeil() {
		paint(Snapshots.ladybugWithNewLife(false), false);

		verify(screenBlockView).displayWholeMaze(any(), any(), eq(LevelRendering.LINES_RENDERING));
		verify(lampVeil, never()).draw(any(), anyInt(), anyInt(), any(), anyDouble());
	}

	@Test
	@DisplayName("avec la lampe, le labyrinthe est dessiné puis couvert du voile, centré sur Ladybug")
	void lampDrawsTheVeil() {
		paint(Snapshots.ladybugWithNewLife(false), true);

		verify(screenBlockView).displayWholeMaze(any(), any(), eq(LevelRendering.LINES_RENDERING));
		verify(lampVeil).draw(any(), eq(96), eq(96), eq(List.of(new Position(0, 0))), eq(192.0));
	}

	@Test
	@DisplayName("pendant l'effet doré, les murs sont dessinés case par case en or, sans image")
	void goldenEffectDrawsCellByCell() {
		paint(Snapshots.ladybugWithNewLife(true), false);

		verify(screenBlockView, times(4)).display(any(), any(), any(), anyInt(), anyInt(), eq(true));
		verify(screenBlockView, never()).displayWholeMaze(any(), any(), any());
		verify(screenBlockView, never()).display(any(), any(), any(), anyInt(), anyInt(), eq(false));
	}

	@Test
	@DisplayName("pendant l'effet doré, les murs en tube sont dorés d'un seul bloc")
	void goldenEffectWithTubeWallsGoldsTheWholeImage() {
		org.mockito.Mockito.when(screenBlockView.usesTubeWalls(LevelRendering.LINES_RENDERING)).thenReturn(true);

		paint(Snapshots.ladybugWithNewLife(true), false);

		verify(screenBlockView).displayWholeMazeGolden(any(), any(), eq(LevelRendering.LINES_RENDERING));
		verify(screenBlockView, never()).display(any(), any(), any(), anyInt(), anyInt(), eq(true));
		verify(screenBlockView, never()).displayWholeMaze(any(), any(), any());
	}

	/** Décalage horizontal appliqué au dessin pour une zone de jeu de la largeur donnée. */
	private double translationFor(int viewWidth) {
		view.setSize(viewWidth, 200);
		var base = Snapshots.inGame(Snapshots.ladybugWithNewLife(false), List.of());
		var snapshot = new GameSnapshot(base.status(), base.numLevel(), base.score(), base.nbrPlayers(),
		        base.ladybugs().getFirst(), base.ghosts(), maze(), false, LevelRendering.LINES_RENDERING, base.scoreMessages(),
		        base.sounds());
		view.onApplicationEvent(new EventGameModel(new Object(), snapshot));
		var graphics = new BufferedImage(viewWidth, 200, BufferedImage.TYPE_INT_RGB).createGraphics();
		view.paintComponent(graphics);
		var translation = graphics.getTransform().getTranslateX();
		graphics.dispose();
		return translation;
	}

	@Test
	@DisplayName("7F-0 : un labyrinthe plus étroit que la zone de jeu est centré")
	void narrowerMazeIsCentered() {
		// labyrinthe de 2 cases (96 px) dans une zone de 200 px : (200 - 96) / 2
		org.assertj.core.api.Assertions.assertThat(translationFor(200)).isEqualTo(52.0);
	}

	@Test
	@DisplayName("7F-0 : un labyrinthe plus large que la zone n'est jamais décalé vers la gauche")
	void wideMazeIsNotShifted() {
		org.assertj.core.api.Assertions.assertThat(translationFor(50)).isZero();
	}
}
