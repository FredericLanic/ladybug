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
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.awt.Cursor;
import java.awt.event.InputEvent;
import java.awt.event.MouseEvent;
import java.util.Collections;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.kycox.game.body.ghost.Ghost.MoveStyle;
import com.kycox.game.body.ghost.GhostColor;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.constant.game.GameStatus;
import com.kycox.game.constant.ghost.GhostStatus;
import com.kycox.game.constant.ladybug.LadybugStatus;
import com.kycox.game.constant.level.LevelRendering;
import com.kycox.game.engine.controller.KeyboardController;
import com.kycox.game.engine.event.EventGameModel;
import com.kycox.game.engine.message.LadybugMessagesBundle;
import com.kycox.game.engine.view.ghost.GhostView;
import com.kycox.game.engine.view.ladybug.LadybugDyingView;
import com.kycox.game.engine.view.ladybug.LadybugView;
import com.kycox.game.engine.view.map.LampVeil;
import com.kycox.game.engine.view.map.MazeTheme;
import com.kycox.game.engine.view.map.ScreenBlockView;
import com.kycox.game.preferences.LocalPreferences;
import com.kycox.game.snapshot.CellSnapshot;
import com.kycox.game.snapshot.GameSnapshot;
import com.kycox.game.snapshot.GhostSnapshot;
import com.kycox.game.snapshot.LadybugSnapshot;
import com.kycox.game.snapshot.MazeSnapshot;
import com.kycox.game.tools.Position;

/** La souris sur la zone de jeu : survol, clic et curseur, sur les zones que l'écran vient de déclarer. */
class CentralViewMouseTest {
	private static final Position ORIGIN = new Position(0, 0);
	private static final int BLOCKS = 15;
	private static final int MAZE_WIDTH = BLOCKS * 48;

	private final DesktopMenu menu = new DesktopMenu(mock(MenuActions.class), 30, 4);
	private CentralView view;

	@BeforeEach
	void createView() {
		var messages = mock(LadybugMessagesBundle.class);
		when(messages.getMessage(anyString())).thenAnswer(call -> call.getArgument(0));
		var ladybugView = mock(LadybugView.class);
		var image = new BufferedImage(48, 48, BufferedImage.TYPE_INT_ARGB);
		when(ladybugView.getStaticView(any())).thenReturn(image);
		when(ladybugView.getChompingImage(anyInt(), any(), any())).thenReturn(image);
		view = new CentralView(mock(GhostView.class), mock(KeyboardController.class), mock(LadybugDyingView.class),
		        ladybugView, mock(ScreenBlockView.class), messages, new LocalPreferences(), MazeTheme.defaults(),
		        mock(LampVeil.class), menu, mock(LocalRoom.class), mock(ClientMode.class));
		view.setSize(MAZE_WIDTH, MAZE_WIDTH);
	}

	private static MazeSnapshot maze() {
		var cell = new CellSnapshot(ORIGIN, false, false, false, false, false, false, false, false, false, -1);
		return new MazeSnapshot(1, BLOCKS, BLOCKS, Collections.nCopies(BLOCKS * BLOCKS, cell));
	}

	private void paintTheMenu() {
		var ladybug = new LadybugSnapshot("Ladybug", ORIGIN, ORIGIN, ORIGIN, LadybugStatus.NORMAL, 3, false, 0, false,
		        false, 1000);
		var snapshot = new GameSnapshot(GameStatus.PROGRAM_PRESENTATION, 1, 0, 1, ladybug, List.of(), maze(), false,
		        LevelRendering.LINES_RENDERING, List.of(), List.of());
		view.onApplicationEvent(new EventGameModel(new Object(), snapshot));
		var graphics = new BufferedImage(view.getWidth(), view.getHeight(), BufferedImage.TYPE_INT_RGB).createGraphics();
		view.paintComponent(graphics);
		graphics.dispose();
	}

	/** La première hauteur où la souris choisit cette entrée, en balayant la colonne {@code windowX}. */
	private int heightOf(DesktopMenu.Entry entry, int windowX) {
		for (var y = 0; y < MAZE_WIDTH; y++) {
			view.mouseMovedTo(windowX, y);
			if (menu.selectedEntry() == entry) {
				return y;
			}
		}
		throw new AssertionError("Aucune zone pour " + entry);
	}

	@Test
	void beforeTheFirstBeatTheMouseDoesNothing() {
		view.mouseMovedTo(100, 100);
		view.mousePressedAt(100, 100);

		assertThat(menu.screen()).isEqualTo(DesktopMenu.Screen.MAIN);
	}

	@Test
	void hoveringAnEntryChoosesItAndShowsAHand() {
		paintTheMenu();

		var y = heightOf(DesktopMenu.Entry.LOCAL_MULTIPLAYER, MAZE_WIDTH / 2);

		assertThat(view.getCursor().getType()).isEqualTo(Cursor.HAND_CURSOR);
		view.mouseMovedTo(MAZE_WIDTH / 2, 1);
		assertThat(view.getCursor().getType()).isEqualTo(Cursor.DEFAULT_CURSOR);
		assertThat(y).isPositive();
	}

	@Test
	void clickingAnEntryOpensIt() {
		paintTheMenu();
		var y = heightOf(DesktopMenu.Entry.CREDITS, MAZE_WIDTH / 2);

		view.mousePressedAt(MAZE_WIDTH / 2, y);

		assertThat(menu.screen()).isEqualTo(DesktopMenu.Screen.CREDITS);
	}

	@Test
	void aWiderWindowCentersTheMazeAndTheZonesFollowIt() {
		view.setSize(MAZE_WIDTH + 280, MAZE_WIDTH);
		paintTheMenu();
		var windowX = 140 + MAZE_WIDTH / 2;

		var y = heightOf(DesktopMenu.Entry.CREDITS, windowX);

		// à gauche du labyrinthe centré, la même colonne ne touche rien
		view.mouseMovedTo(100, y);
		assertThat(view.getCursor().getType()).isEqualTo(Cursor.DEFAULT_CURSOR);
	}

	@Test
	void aRealMouseMoveAndAPressReachTheZones() {
		paintTheMenu();
		var y = heightOf(DesktopMenu.Entry.CREDITS, MAZE_WIDTH / 2);

		var move = new MouseEvent(view, MouseEvent.MOUSE_MOVED, 0, 0, MAZE_WIDTH / 2, y, 0, false);
		java.util.Arrays.stream(view.getMouseMotionListeners()).forEach(listener -> listener.mouseMoved(move));
		var press = new MouseEvent(view, MouseEvent.MOUSE_PRESSED, 0, InputEvent.BUTTON1_DOWN_MASK, MAZE_WIDTH / 2, y,
		        1, false, MouseEvent.BUTTON1);
		java.util.Arrays.stream(view.getMouseListeners()).forEach(listener -> listener.mousePressed(press));

		assertThat(menu.screen()).isEqualTo(DesktopMenu.Screen.CREDITS);
	}

	@Test
	void aRightClickDoesNothing() {
		paintTheMenu();
		var y = heightOf(DesktopMenu.Entry.CREDITS, MAZE_WIDTH / 2);

		var press = new MouseEvent(view, MouseEvent.MOUSE_PRESSED, 0, InputEvent.BUTTON3_DOWN_MASK, MAZE_WIDTH / 2, y,
		        1, true, MouseEvent.BUTTON3);
		java.util.Arrays.stream(view.getMouseListeners()).forEach(listener -> listener.mousePressed(press));

		assertThat(menu.screen()).isEqualTo(DesktopMenu.Screen.MAIN);
	}
}
