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

import org.junit.jupiter.api.Test;

/** Les écrans « en ligne » du menu, dessinés hors écran : les textes demandés et le dessin du code. */
class MenuScreenOnlineTest {
	private static final int BLOCKS = 15;

	private final MenuActions actions = mock(MenuActions.class);
	private final DesktopMenu menu = new DesktopMenu(actions, 30, 4);
	private final List<String> askedKeys = new ArrayList<>();
	private final BufferedImage image = new BufferedImage(600, 600, BufferedImage.TYPE_INT_ARGB);
	private final Graphics2D g2d = image.createGraphics();
	private final ScreenFrame frame;
	private final LadybugView ladybug = mock(LadybugView.class);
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
		screen = new MenuScreen(menu, text, new ScreenMessages(bundle), new LocalPreferences(), ladybug, new ClickZones());
		when(actions.isOnlineAvailable()).thenReturn(true);
	}

	private void apply(MenuCommand... commands) {
		for (var command : commands) {
			menu.apply(command);
		}
	}

	private void openOnline() {
		apply(MenuCommand.DOWN, MenuCommand.DOWN, MenuCommand.CONFIRM); // « Multijoueur web », la troisième entrée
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
	void theOnlineScreenListsCreateJoinAndReturn() {
		openOnline();

		screen.draw(g2d, frame);

		assertThat(askedKeys).containsExactly("menu.online.create", "menu.online.join", "menu.return");
		assertThat(somethingIsDrawn()).isTrue();
	}

	@Test
	void theCodeScreenShowsTheCellsInTheSystemFontAndTheHints() {
		openOnline();
		apply(MenuCommand.DOWN, MenuCommand.CONFIRM);
		menu.type('K');
		menu.type('3');

		screen.draw(g2d, frame);

		assertThat(askedKeys).containsExactly("menu.online.code", "menu.online.code.hint1",
		        "menu.online.code.hint2");
		assertThat(somethingIsDrawn()).isTrue();
	}

	@Test
	void whileConnectingTheScreenSaysTheServerMayBeWakingUp() {
		openOnline();
		apply(MenuCommand.CONFIRM);

		screen.draw(g2d, frame);

		assertThat(askedKeys).containsExactly("menu.online.connecting", "menu.online.waking");
	}

	@Test
	void aFailureShowsItsOwnMessage() {
		openOnline();
		apply(MenuCommand.CONFIRM);
		menu.showProgress(OnlineProgress.WRONG_ACCESS_CODE);

		screen.draw(g2d, frame);

		assertThat(askedKeys).containsExactly("menu.online.wrong_access_code");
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
