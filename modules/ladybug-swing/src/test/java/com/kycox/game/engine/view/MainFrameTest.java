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

import com.kycox.game.engine.controller.KeyboardController;
import com.kycox.game.engine.controller.ClientMode;
import com.kycox.game.engine.controller.LocalRoom;
import com.kycox.game.menu.DesktopMenu;
import com.kycox.game.menu.MenuActions;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeFalse;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.awt.BorderLayout;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;

import javax.swing.WindowConstants;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import com.kycox.game.engine.view.down.PageEndView;
import com.kycox.game.engine.view.down.StatusGameView;
import com.kycox.game.engine.view.images.Screen;
import com.kycox.game.engine.view.left.PageLeftView;

/**
 * Fenêtre principale (I17a) : place, titre et découpage en zones. Une fenêtre ne peut pas exister
 * sur une machine sans affichage (intégration continue) : ces tests ne tournent que sur un poste
 * avec écran. La fenêtre n'est jamais montrée.
 */
class MainFrameTest {

	private static final Rectangle USABLE = new Rectangle(0, 33, 1470, 923);

	private MainFrame frame;
	private CentralView gameView;
	private PageEndView pageEndView;
	private PageLeftView pageLeftView;

	@BeforeEach
	void createFrame() {
		assumeFalse(GraphicsEnvironment.isHeadless(), "pas d'écran : machine sans affichage");
		var screen = mock(Screen.class);
		when(screen.getUsableBounds()).thenReturn(USABLE);
		when(screen.getScreenWidth()).thenReturn(1470.0);
		when(screen.getGameZoneWidth()).thenReturn(1008.0);
		when(screen.getEdgeGameSide()).thenReturn(720.0);
		when(screen.getBottomZoneHeight()).thenReturn(101.0);
		when(screen.getTopHeight()).thenReturn(51.0);
		when(screen.getBottomGapHeight()).thenReturn(51.0);
		when(screen.getBorderWidth()).thenReturn(231.0);
		// vrais panneaux, jamais dessinés : leurs dépendances ne servent pas ici
		gameView = new CentralView(null, mock(KeyboardController.class), null, null, null, null, null, null, null,
		        new DesktopMenu(mock(MenuActions.class), 30), mock(LocalRoom.class), mock(ClientMode.class));
		pageEndView = new PageEndView(null, null, null, screen, new StatusGameView());
		pageLeftView = new PageLeftView(null);
		frame = new MainFrame(gameView, pageEndView, pageLeftView, screen);
		ReflectionTestUtils.invokeMethod(frame, "init");
	}

	@AfterEach
	void closeFrame() {
		if (frame != null) {
			frame.dispose();
		}
	}

	@Test
	@DisplayName("La fenêtre occupe la place disponible de l'écran, sans bordure, avec son titre et son icône")
	void frameFillsTheUsableArea() {
		assertThat(frame.getBounds()).isEqualTo(USABLE);
		assertThat(frame.isUndecorated()).isTrue();
		assertThat(frame.getTitle()).isEqualTo("Ladybug by Kycox");
		assertThat(frame.getIconImage()).isNotNull();
		assertThat(frame.getDefaultCloseOperation()).isEqualTo(WindowConstants.EXIT_ON_CLOSE);
	}

	@Test
	@DisplayName("Le labyrinthe au centre, la colonne de gauche à gauche, cinq zones en tout")
	void panelsArePlacedAroundTheMaze() {
		var layout = (BorderLayout) frame.getContentPane().getLayout();
		assertThat(layout.getLayoutComponent(BorderLayout.CENTER)).isSameAs(gameView);
		assertThat(layout.getLayoutComponent(BorderLayout.LINE_START)).isSameAs(pageLeftView);
		assertThat(frame.getContentPane().getComponentCount()).isEqualTo(5);
	}
}
