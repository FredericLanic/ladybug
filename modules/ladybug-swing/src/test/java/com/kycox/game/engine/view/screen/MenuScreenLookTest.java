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
package com.kycox.game.engine.view.screen;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import org.junit.jupiter.api.Test;

import com.kycox.game.body.ladybug.LadybugColor;
import com.kycox.game.engine.message.LadybugMessagesBundle;
import com.kycox.game.engine.view.images.GameFont;
import com.kycox.game.engine.view.ladybug.LadybugView;
import com.kycox.game.menu.ClickZones;
import com.kycox.game.menu.DesktopMenu;
import com.kycox.game.menu.MenuActions;
import com.kycox.game.menu.MenuCommand;
import com.kycox.game.preferences.LocalPreferences;
import com.kycox.game.snapshot.GameSnapshot;

/** L'habillage du menu comme sur la page web : un titre, des entrées encadrées, l'entrée choisie remplie. */
class MenuScreenLookTest {
	private static final int BLOCKS = 15;
	private static final int SIZE = BLOCKS * 48;
	private static final int FILLED = 0xFF6464FF;
	private static final int GREYED_FRAME = 0xFF444444;

	private final MenuActions actions = mock(MenuActions.class);
	private final DesktopMenu menu = new DesktopMenu(actions, 30, 4);
	private final BufferedImage image = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
	private final Graphics2D g2d = image.createGraphics();
	private final LadybugView ladybug = mock(LadybugView.class);
	private final ScreenFrame frame;
	private final ClickZones zones = new ClickZones();
	private final MenuScreen screen;

	MenuScreenLookTest() {
		var bundle = mock(LadybugMessagesBundle.class);
		when(bundle.getMessage(anyString())).thenReturn("Texte");
		var snapshot = mock(GameSnapshot.class, RETURNS_DEEP_STUBS);
		when(snapshot.maze().nbrBlocksByLine()).thenReturn(BLOCKS);
		when(snapshot.maze().nbrLines()).thenReturn(BLOCKS);
		when(ladybug.getStaticView(any())).thenReturn(new BufferedImage(48, 48, BufferedImage.TYPE_INT_ARGB));
		frame = new ScreenFrame(snapshot, null);
		var text = new CenteredText(GameFont.PACFONT.getDefaultFont(), g2d::getFontMetrics);
		screen = new MenuScreen(menu, text, new ScreenMessages(bundle), new LocalPreferences(), ladybug, zones);
	}

	private int count(int argb) {
		var count = 0;
		for (var x = 0; x < SIZE; x++) {
			for (var y = 0; y < SIZE; y++) {
				if (image.getRGB(x, y) == argb) {
					count++;
				}
			}
		}
		return count;
	}

	/** La hauteur moyenne du remplissage bleu : où est l'entrée choisie. */
	private double filledHeight() {
		long sum = 0;
		long count = 0;
		for (var x = 0; x < SIZE; x++) {
			for (var y = 0; y < SIZE; y++) {
				if (image.getRGB(x, y) == FILLED) {
					sum += y;
					count++;
				}
			}
		}
		return (double) sum / count;
	}

	@Test
	void theTitleCarriesTheLadybugOfTheGame() {
		screen.draw(g2d, frame);

		verify(ladybug).getStaticView(LadybugColor.BLUE);
	}

	@Test
	void theChosenEntryIsFilledInsteadOfBeingWrittenInYellow() {
		screen.draw(g2d, frame);

		// un cadre d'au moins six cases de large et de la hauteur d'une ligne
		assertThat(count(FILLED)).isGreaterThan(6 * 48 * 30);
	}

	@Test
	void theFillFollowsTheChoiceDownTheMenu() {
		when(actions.isOnlineAvailable()).thenReturn(true);
		screen.draw(g2d, frame);
		var first = filledHeight();
		menu.apply(MenuCommand.DOWN);
		image.createGraphics().clearRect(0, 0, SIZE, SIZE);
		screen.draw(g2d, frame);

		assertThat(filledHeight()).isGreaterThan(first);
	}

	@Test
	void anUnavailableEntryHasAGreyedFrame() {
		when(actions.isOnlineAvailable()).thenReturn(false);

		screen.draw(g2d, frame);

		assertThat(count(GREYED_FRAME)).isPositive();
	}

	@Test
	void theSettingsHaveTheirFramedEntriesToo() {
		when(actions.isOnlineAvailable()).thenReturn(true);
		while (menu.selectedEntry() != DesktopMenu.Entry.SETTINGS) {
			menu.apply(MenuCommand.DOWN);
		}
		menu.apply(MenuCommand.CONFIRM);
		screen.draw(g2d, frame);

		assertThat(menu.screen()).isEqualTo(DesktopMenu.Screen.SETTINGS);
		assertThat(count(FILLED)).isGreaterThan(6 * 48 * 30);
	}

	@Test
	void theCreditsKeepTheirTextPlainAndTheReturnEntryFramed() {
		when(actions.isOnlineAvailable()).thenReturn(true);
		while (menu.selectedEntry() != DesktopMenu.Entry.CREDITS) {
			menu.apply(MenuCommand.DOWN);
		}
		menu.apply(MenuCommand.CONFIRM);
		screen.draw(g2d, frame);

		assertThat(menu.screen()).isEqualTo(DesktopMenu.Screen.CREDITS);
		assertThat(count(FILLED)).isGreaterThan(6 * 48 * 30);
	}

	/** La ligne de base de la première entrée : le menu commence sous le titre, et les entrées sont à 72 pixels. */
	private int firstEntryY() {
		return MenuLayout.firstBoxTop(frame) + 36;
	}

	@Test
	void everyAvailableEntryIsAZoneWhereTheMouseChoosesAndOpensIt() {
		when(actions.isOnlineAvailable()).thenReturn(true);
		screen.draw(g2d, frame);

		// la deuxième entrée : « Multijoueur local »
		var secondY = firstEntryY() + 72 - 10;
		assertThat(zones.hover(SIZE / 2, secondY)).isTrue();
		assertThat(menu.selectedEntry()).isEqualTo(DesktopMenu.Entry.LOCAL_MULTIPLAYER);
		assertThat(zones.click(SIZE / 2, firstEntryY() + 4 * 72 - 10)).isTrue();
		assertThat(menu.screen()).isEqualTo(DesktopMenu.Screen.CREDITS);
	}

	@Test
	void anUnavailableEntryIsNotAZone() {
		when(actions.isOnlineAvailable()).thenReturn(false);
		screen.draw(g2d, frame);

		assertThat(zones.click(SIZE / 2, firstEntryY() + 2 * 72 - 10)).isFalse();
	}

	@Test
	void theTextsAndTheTitleAreNotZones() {
		screen.draw(g2d, frame);

		assertThat(zones.hover(SIZE / 2, 20)).isFalse();
		assertThat(zones.hover(SIZE / 2, firstEntryY() + 5 * 72 - 10)).isFalse();
	}

	@Test
	void drawingAgainDeclaresTheZonesOfTheNewScreenOnly() {
		when(actions.isOnlineAvailable()).thenReturn(true);
		screen.draw(g2d, frame);
		menu.click(DesktopMenu.Entry.CREDITS);
		zones.clear();
		screen.draw(g2d, frame);

		// les crédits n'ont qu'une zone : « Retour »
		var hits = 0;
		for (var y = 0; y < SIZE; y++) {
			if (zones.hover(SIZE / 2, y)) {
				hits++;
			}
		}
		assertThat(hits).isBetween(20, 80);
		for (var y = 0; menu.screen() == DesktopMenu.Screen.CREDITS && y < SIZE; y++) {
			zones.click(SIZE / 2, y);
		}
		assertThat(menu.screen()).isEqualTo(DesktopMenu.Screen.MAIN);
	}
}
