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
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.kycox.game.body.ladybug.LadybugColor;
import com.kycox.game.engine.controller.LocalRoom;
import com.kycox.game.engine.controller.LocalRoom.Seat;
import com.kycox.game.engine.message.LadybugMessagesBundle;
import com.kycox.game.engine.view.ladybug.LadybugView;
import com.kycox.game.input.InputSource;
import com.kycox.game.menu.ClickZones;
import com.kycox.game.menu.DesktopMenu;
import com.kycox.game.menu.MenuActions;
import com.kycox.game.snapshot.GameSnapshot;
import com.kycox.game.snapshot.LadybugSnapshot;
import com.kycox.game.tools.GameMainConstants;

/** La salle du poste, dessinée sur un faux écran : les textes, les couleurs et les personnages de chaque ligne. */
class RoomScreenTest {
	private static final int BLOCKS = 15;

	private final LocalRoom room = mock(LocalRoom.class);
	private final ClickZones clickZones = new ClickZones();
	private final MenuActions actions = mock(MenuActions.class);
	private final DesktopMenu menu = new DesktopMenu(actions, 30);
	private final ChaseStrip chaseStrip = mock(ChaseStrip.class);
	private final LadybugView ladybugView = mock(LadybugView.class);
	private final Graphics2D g2d = mock(Graphics2D.class);
	private final GameSnapshot snapshot = mock(GameSnapshot.class, RETURNS_DEEP_STUBS);
	private final List<String> askedKeys = new ArrayList<>();
	private final RoomScreen screen;
	private final ScreenFrame frame;

	RoomScreenTest() {
		var bundle = mock(LadybugMessagesBundle.class);
		when(bundle.getMessage(anyString())).thenAnswer(call -> {
			String key = call.getArgument(0);
			askedKeys.add(key);
			return key;
		});
		when(snapshot.maze().nbrBlocksByLine()).thenReturn(BLOCKS);
		when(snapshot.maze().nbrLines()).thenReturn(BLOCKS);
		when(snapshot.ghosts()).thenReturn(List.of());
		when(snapshot.ladybugs()).thenReturn(List.of());
		frame = ScreenFrame.inWindow(snapshot, null, BLOCKS * GameMainConstants.BLOCK_SIZE, 720);
		var metricsSource = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB).createGraphics();
		var text = new CenteredText(MenuLayout.TEXT_FONT, metricsSource::getFontMetrics);
		when(g2d.getFont()).thenReturn(MenuLayout.TEXT_FONT);
		var characters = new CharacterViews(null, ladybugView, null);
		var messages = new ScreenMessages(bundle);
		when(ladybugView.getStaticView(any())).thenReturn(new BufferedImage(48, 48, BufferedImage.TYPE_INT_ARGB));
		var roomMenu = new RoomMenu(menu, new MenuColumn(text, ladybugView),
		        chaseStrip, text, messages, clickZones, mock(SoundButton.class));
		screen = new RoomScreen(roomMenu,
		        new LocalRoomPart(room, characters, text, messages, clickZones));
		when(room.ladybugCount()).thenReturn(2);
	}

	private List<String> drawnTexts() {
		var texts = ArgumentCaptor.forClass(String.class);
		verify(g2d, atLeastOnce()).drawString(texts.capture(), anyInt(), anyInt());
		return texts.getAllValues();
	}

	@Test
	void anEmptyRoomShowsTheCountsAndThePlayButton() {
		when(room.seats()).thenReturn(List.of());

		screen.draw(g2d, frame);

		assertThat(askedKeys).containsExactly("menu.solo", "menu.multiplayer.web", "menu.multiplayer.local",
		        "room.players", "room.ladybugs", "room.play", "menu.settings", "menu.credits");
	}

	@Test
	void aSeatShowsTheCharacterAndTheDevice() {
		when(room.seats()).thenReturn(List.of(new Seat(InputSource.KEYBOARD_ZQSD, "Zorg", false)));

		screen.draw(g2d, frame);

		assertThat(drawnTexts()).contains("Zorg", "room.device.KEYBOARD_ZQSD");
	}

	@Test
	void theLadybugSeatUsesTheLadybugLabelAndTheColorOfThePhoto() {
		var image = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
		var ladybug = mock(LadybugSnapshot.class);
		when(ladybug.name()).thenReturn("Ladybug");
		when(ladybug.color()).thenReturn(LadybugColor.RED);
		when(snapshot.ladybugs()).thenReturn(List.of(ladybug));
		when(ladybugView.getImage(GameMainConstants.POINT_RIGHT, LadybugColor.RED)).thenReturn(image);
		when(room.seats()).thenReturn(List.of(new Seat(InputSource.KEYBOARD_ARROWS, "Ladybug", true)));

		screen.draw(g2d, frame);

		assertThat(askedKeys).contains("room.ladybug");
		verify(g2d).drawImage(eq((Image) image), anyInt(), anyInt(), anyInt(), anyInt(), eq(null));
	}

	@Test
	void aSeatWithoutCharacterIsWatching() {
		when(room.seats()).thenReturn(List.of(new Seat(InputSource.KEYBOARD_IJKL, null, false)));

		screen.draw(g2d, frame);

		assertThat(askedKeys).contains("room.watching");
	}

	@Test
	void theRoomOpensUnderItsEntryWithAGapBeforeAndAfter() {
		when(room.seats()).thenReturn(List.of());

		screen.draw(g2d, frame);

		assertThat(boxTops()).containsSubsequence(167, 213, 259, 317, 453, 499);
	}

	@Test
	void aRoomOfFourLeavesTheWholeMenuInTheWindow() {
		var seat = new Seat(InputSource.KEYBOARD_ARROWS, null, false);
		when(room.seats()).thenReturn(List.of(seat, seat, seat, seat));

		screen.draw(g2d, frame);

		assertThat(boxTops()).containsSubsequence(317, 597, 643);
		assertThat(drawnTexts()).contains("4", "2");
	}

	/** Clique sur « − » ou « + » de la ligne des joueurs (0) ou des Ladybug (1). */
	private boolean clickOnTheSign(int row, boolean plus) {
		var center = BLOCKS * GameMainConstants.BLOCK_SIZE / 2;
		return clickZones.click(center + (plus ? 126 : 26), 343 + 36 * row);
	}

	@Test
	void theSignsChangeThePlayersAndTheLadybugsWithTheMouse() {
		when(room.seats()).thenReturn(List.of());
		when(room.canAddPlayer()).thenReturn(true);
		when(room.canRemovePlayer()).thenReturn(true);
		when(room.canAddLadybug()).thenReturn(true);
		when(room.canRemoveLadybug()).thenReturn(true);
		screen.draw(g2d, frame);

		clickOnTheSign(0, true);
		clickOnTheSign(0, false);
		clickOnTheSign(1, true);
		clickOnTheSign(1, false);

		verify(room).addPlayer();
		verify(room).removeLastPlayer();
		verify(room).changeLadybugCount(1);
		verify(room).changeLadybugCount(-1);
	}

	@Test
	void aUselessSignIsGrayedAndDoesNothing() {
		when(room.seats()).thenReturn(List.of());
		screen.draw(g2d, frame);

		assertThat(clickOnTheSign(0, true)).isFalse();
		assertThat(clickOnTheSign(1, false)).isFalse();

		var colors = ArgumentCaptor.forClass(Color.class);
		verify(g2d, atLeastOnce()).setColor(colors.capture());
		assertThat(colors.getAllValues()).contains(new Color(0x888888));
	}

	@Test
	void clickingAMenuEntryLeavesTheRoom() {
		when(room.seats()).thenReturn(List.of());
		screen.draw(g2d, frame);

		assertThat(clickZones.click(BLOCKS * GameMainConstants.BLOCK_SIZE / 2, 186)).isTrue();

		verify(actions).leaveRoom();
	}

	/** Clique tous les 2 pixels sur la première ligne de joueur, de gauche à droite. */
	private void clickAlongTheFirstSeat() {
		var left = BLOCKS * GameMainConstants.BLOCK_SIZE / 2 - 140;
		for (var x = left; x < left + 280; x += 2) {
			clickZones.click(x, 343 + 36 * 2);
		}
	}

	@Test
	void theChevronsChangeTheCharacterAndTheDevice() {
		when(room.seats()).thenReturn(List.of(new Seat(InputSource.KEYBOARD_ZQSD, "Zorg", false)));
		screen.draw(g2d, frame);

		clickAlongTheFirstSeat();

		verify(room, atLeastOnce()).selectCharacter(InputSource.KEYBOARD_ZQSD, -1);
		verify(room, atLeastOnce()).selectCharacter(InputSource.KEYBOARD_ZQSD, 1);
		verify(room, atLeastOnce()).selectDevice(InputSource.KEYBOARD_ZQSD, -1);
		verify(room, atLeastOnce()).selectDevice(InputSource.KEYBOARD_ZQSD, 1);
	}

	/** Le bouton « Jouer » est sous les deux lignes de nombres, dans une salle vide. */
	private boolean clickOnPlay() {
		return clickZones.click(BLOCKS * GameMainConstants.BLOCK_SIZE / 2, 343 + 36 * 2);
	}

	@Test
	void thePlayButtonStartsTheGame() {
		when(room.seats()).thenReturn(List.of());
		when(room.canLaunch()).thenReturn(true);
		screen.draw(g2d, frame);

		assertThat(clickOnPlay()).isTrue();

		verify(room).launch();
	}

	@Test
	void theGrayedPlayButtonDoesNothing() {
		when(room.seats()).thenReturn(List.of());
		screen.draw(g2d, frame);

		assertThat(clickOnPlay()).isFalse();
	}

	@Test
	void theLocalEntryIsSelectedAndTheUnavailableOneIsGrayed() {
		when(room.seats()).thenReturn(List.of());

		screen.draw(g2d, frame);

		var colors = ArgumentCaptor.forClass(Color.class);
		verify(g2d, atLeastOnce()).setColor(colors.capture());
		assertThat(colors.getAllValues()).contains(EntryBox.FRAME, new Color(0x444444));
		verify(g2d).fillRoundRect(anyInt(), eq(259), anyInt(), anyInt(), anyInt(), anyInt());
	}

	@Test
	void theRoomHidesTheMaze() {
		assertThat(screen.showsMaze()).isFalse();
	}

	@Test
	void theChaseRunsAboveTheMenu() {
		when(room.seats()).thenReturn(List.of());

		screen.draw(g2d, frame);

		verify(chaseStrip).draw(g2d, frame, MenuLayout.chaseTop(frame));
	}

	private List<Integer> boxTops() {
		var tops = ArgumentCaptor.forClass(Integer.class);
		verify(g2d, atLeastOnce()).drawRoundRect(anyInt(), tops.capture(), anyInt(), anyInt(), anyInt(), anyInt());
		return tops.getAllValues();
	}
}
