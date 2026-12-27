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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kycox.game.engine.message.LadybugMessagesBundle;
import com.kycox.game.engine.view.images.GameFont;
import com.kycox.game.engine.view.ladybug.LadybugView;
import com.kycox.game.menu.ClickZones;
import com.kycox.game.menu.DesktopMenu;
import com.kycox.game.menu.MenuActions;
import com.kycox.game.menu.MenuCommand;
import com.kycox.game.menu.OnlineProgress;
import com.kycox.game.preferences.LocalPreferences;
import com.kycox.game.snapshot.GameSnapshot;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

import org.junit.jupiter.api.Test;

/** Les écrans « en ligne » du menu, dessinés hors écran : les textes demandés et le dessin du code. */
class MenuScreenOnlineTest {
	private static final int BLOCKS = 15;
	private static final int YELLOW = 0xFFFFFF00;

	private final MenuActions actions = mock(MenuActions.class);
	private final DesktopMenu menu = new DesktopMenu(actions, 30);
	private final List<String> askedKeys = new ArrayList<>();
	private final BufferedImage image = new BufferedImage(600, 600, BufferedImage.TYPE_INT_ARGB);
	private final Graphics2D g2d = image.createGraphics();
	private final ScreenFrame frame;
	private final LadybugView ladybug = mock(LadybugView.class);
	private final ClickZones zones = new ClickZones();
	private final MenuScreen screen;

	MenuScreenOnlineTest() {
		when(ladybug.getStaticView(any())).thenReturn(new BufferedImage(48, 48, BufferedImage.TYPE_INT_ARGB));
		var bundle = mock(LadybugMessagesBundle.class);
		when(bundle.getMessage(anyString())).thenAnswer(call -> {
			askedKeys.add(call.getArgument(0));
			return "xx";
		});
		var snapshot = mock(GameSnapshot.class, RETURNS_DEEP_STUBS);
		when(snapshot.maze().nbrBlocksByLine()).thenReturn(BLOCKS);
		when(snapshot.maze().nbrLines()).thenReturn(BLOCKS);
		frame = new ScreenFrame(snapshot, null);
		var text = new CenteredText(GameFont.PACFONT.getDefaultFont(), g2d::getFontMetrics);
		screen = new MenuScreen(menu, text, new ScreenMessages(bundle), new LocalPreferences(), ladybug, zones);
		when(actions.isOnlineAvailable()).thenReturn(true);
	}

	private void apply(MenuCommand... commands) {
		for (var command : commands) {
			menu.apply(command);
		}
	}

	private void openOnline() {
		apply(MenuCommand.DOWN, MenuCommand.CONFIRM); // « Multijoueur », la deuxième entrée
		assertThat(menu.screen()).isEqualTo(DesktopMenu.Screen.ONLINE);
	}

	private boolean somethingIsDrawn() {
		for (var x = 0; x < image.getWidth(); x++) {
			for (var y = 0; y < image.getHeight(); y++) {
				if (image.getRGB(x, y) != 0) {
					return true;
				}
			}
		}
		return false;
	}

	@Test
	void theSettingsOpenUnderTheirEntryAndPushTheCreditsDown() {
		apply(MenuCommand.DOWN, MenuCommand.DOWN, MenuCommand.DOWN, MenuCommand.CONFIRM); // « Paramètres »
		assertThat(menu.screen()).isEqualTo(DesktopMenu.Screen.SETTINGS);

		screen.draw(g2d, frame);

		assertThat(askedKeys).containsExactly("menu.solo", "menu.multiplayer.web", "menu.multiplayer.local",
		        "menu.settings", "menu.lamp", "menu.off", "menu.start.level",
		        "menu.credits");
	}

	@Test
	void theCreditsOpenUnderTheirEntryWithoutAReturnEntry() {
		apply(MenuCommand.DOWN, MenuCommand.DOWN, MenuCommand.DOWN, MenuCommand.DOWN, MenuCommand.CONFIRM);
		assertThat(menu.screen()).isEqualTo(DesktopMenu.Screen.CREDITS);

		screen.draw(g2d, frame);

		assertThat(askedKeys).containsExactly("menu.solo", "menu.multiplayer.web", "menu.multiplayer.local",
		        "menu.settings", "menu.credits", "credits.author", "credits.licence", "credits.source.code",
		        "credits.sounds");
	}

	@Test
	void theOnlineFramesOpenUnderTheEntriesWithoutTheHelpHint() {
		openOnline();

		screen.draw(g2d, frame);

		assertThat(askedKeys).containsExactly("menu.solo", "menu.multiplayer.web", "room.players",
		        "room.ladybugs", "menu.online.code.label", "menu.online.join", "menu.online.create",
		        "room.play", "menu.multiplayer.local",
		        "menu.settings", "menu.credits");
		assertThat(somethingIsDrawn()).isTrue();
	}

	/** Clique de {@code fromX} vers la droite sur la ligne de ce rang, jusqu'au premier effet ; rend où il a eu lieu. */
	private int clickAlongTheRow(int row, int fromX, BooleanSupplier hasHappened) {
		for (var x = fromX; x < image.getWidth(); x += 2) {
			zones.click(x, rowCenter(row));
			if (hasHappened.getAsBoolean()) {
				return x;
			}
		}
		throw new AssertionError("Aucun clic n'a eu d'effet");
	}

	private int createFrameTop() {
		return MenuLayout.boxTopFrom(MenuLayout.firstBoxTop(frame), 2) + MenuLayout.SECTION_GAP;
	}

	/** Le milieu d'une ligne du cadre : joueurs 0, Ladybug 1, code 2, créer 3, jouer 4. */
	private int rowCenter(int row) {
		return createFrameTop() + 26 + 40 * row;
	}

	@Test
	void theSignsAndTheCreateButtonAreZones() {
		openOnline();
		screen.draw(g2d, frame);

		zones.click(frame.width() / 2 + 126, rowCenter(0)); // « + » des joueurs
		zones.click(frame.width() / 2 + 126, rowCenter(1)); // « + » des Ladybug
		zones.click(frame.width() / 2 + 90, rowCenter(3)); // « Créer »

		verify(actions).createOnline(eq(menu.settings()), eq(3), eq(2), any());
	}

	@Test
	void theSignsDoNothingWhileConnecting() {
		openOnline();
		apply(MenuCommand.CONFIRM);
		screen.draw(g2d, frame);

		assertThat(zones.click(frame.width() / 2 + 126, rowCenter(0))).isFalse();
		assertThat(zones.click(frame.width() / 2 + 126, rowCenter(1))).isFalse();
	}

	@Test
	void theCodeFieldIsAZoneThatTakesTheLetters() {
		openOnline();
		screen.draw(g2d, frame);

		clickAlongTheRow(2, 0, () -> menu.isEnteringCode());

		assertThat(menu.selectedOnlineEntry()).isEqualTo(DesktopMenu.OnlineEntry.JOIN);
	}

	@Test
	void theJoinButtonIsNotAZoneWithoutACompleteCode() {
		openOnline();
		apply(MenuCommand.DOWN);
		menu.type('K');
		screen.draw(g2d, frame);

		assertThat(zones.click(frame.width() / 2 + 90, rowCenter(2))).isFalse();
	}

	@Test
	void theJoinButtonJoinsWithACompleteCode() {
		openOnline();
		apply(MenuCommand.DOWN);
		"K3M9".chars().forEach(letter -> menu.type((char) letter));
		screen.draw(g2d, frame);

		zones.click(frame.width() / 2 + 90, rowCenter(2));

		verify(actions).joinOnline(eq("K3M9"), any());
	}

	@Test
	void theCreateButtonTakesTheWholeWidthOfTheFrame() {
		openOnline();
		screen.draw(g2d, frame);

		zones.click(frame.width() / 2 - 130, rowCenter(3));

		verify(actions).createOnline(eq(menu.settings()), eq(2), eq(1), any());
	}

	@Test
	void thePlayButtonCannotBeClickedBeforeTheRoom() {
		openOnline();
		screen.draw(g2d, frame);

		assertThat(zones.click(frame.width() / 2 + 90, rowCenter(4))).isFalse();
		assertThat(askedKeys).contains("room.play");
	}

	@Test
	void anEntryStaysAZoneWhileTheFrameIsOpen() {
		openOnline();
		screen.draw(g2d, frame);

		var formHeight = 212;
		var belowTheFrame = createFrameTop() + formHeight + MenuLayout.SECTION_GAP;
		var creditsTop = MenuLayout.boxTopFrom(belowTheFrame, 2);

		assertThat(zones.click(frame.width() / 2, creditsTop + 19)).isTrue();

		assertThat(menu.screen()).isEqualTo(DesktopMenu.Screen.CREDITS);
	}

	@Test
	void theCursorUnderTheCodeShowsOnlyWhenTheCodeFrameHasTheHand() {
		openOnline();
		screen.draw(g2d, frame);
		assertThat(countOf(YELLOW)).isZero();

		apply(MenuCommand.DOWN);
		menu.type('K');
		screen.draw(g2d, frame);

		assertThat(countOf(YELLOW)).isPositive();
	}

	private int countOf(int argb) {
		var count = 0;
		for (var x = 0; x < image.getWidth(); x++) {
			for (var y = 0; y < image.getHeight(); y++) {
				if (image.getRGB(x, y) == argb) {
					count++;
				}
			}
		}
		return count;
	}

	@Test
	void whileConnectingTheFrameOnlySaysItIsConnecting() {
		openOnline();
		apply(MenuCommand.CONFIRM);

		screen.draw(g2d, frame);

		assertThat(askedKeys).contains("menu.online.connecting").doesNotContain("menu.online.waking");
	}

	@Test
	void whileConnectingTheWholeMenuStaysUnderTheState() {
		openOnline();
		apply(MenuCommand.CONFIRM);

		screen.draw(g2d, frame);

		assertThat(askedKeys).contains("menu.solo", "menu.multiplayer.local", "menu.multiplayer.web", "menu.settings",
		        "menu.credits", "room.players", "menu.online.create", "menu.online.code.label",
		        "menu.online.join");
		assertThat(askedKeys).doesNotContain("f1ForHelp");
	}

	@Test
	void aFailureShowsItsOwnMessage() {
		openOnline();
		apply(MenuCommand.CONFIRM);
		menu.showProgress(OnlineProgress.WRONG_ACCESS_CODE);

		screen.draw(g2d, frame);

		assertThat(askedKeys).contains("menu.online.wrong_access_code").doesNotContain("menu.online.waking");
	}

	@Test
	void everyProgressHasAMessageKey() {
		openOnline();
		apply(MenuCommand.CONFIRM);
		for (var progress : OnlineProgress.values()) {
			menu.showProgress(progress);
			screen.draw(g2d, frame);
		}

		assertThat(askedKeys).contains("menu.online.connected", "menu.online.not_configured",
		        "menu.online.too_many_attempts", "menu.online.unreachable", "menu.online.unexpected_answer",
		        "menu.online.outdated", "menu.online.server_full", "menu.online.unknown_session");
	}
}
