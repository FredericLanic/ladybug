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
import com.kycox.game.engine.controller.LocalRoom.RosterButton;
import com.kycox.game.engine.controller.LocalRoom.Seat;
import com.kycox.game.engine.message.LadybugMessagesBundle;
import com.kycox.game.engine.view.images.GameFont;
import com.kycox.game.engine.view.ladybug.LadybugView;
import com.kycox.game.input.InputSource;
import com.kycox.game.snapshot.GameSnapshot;
import com.kycox.game.snapshot.LadybugSnapshot;
import com.kycox.game.tools.GameMainConstants;

/** La salle du poste, dessinée sur un faux écran : les textes, les couleurs et les personnages de chaque ligne. */
class RoomScreenTest {
	private static final int BLOCKS = 15;

	private final LocalRoom room = mock(LocalRoom.class);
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
		frame = new ScreenFrame(snapshot, null);
		var metricsSource = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB).createGraphics();
		var text = new CenteredText(GameFont.PACFONT.getDefaultFont(), metricsSource::getFontMetrics);
		when(g2d.getFont()).thenReturn(GameFont.PACFONT.getDefaultFont());
		var characters = new CharacterViews(null, ladybugView, null);
		screen = new RoomScreen(room, characters, mock(BodiesDrawing.class), text, new ScreenMessages(bundle));
		when(room.ladybugCount()).thenReturn(2);
		when(room.isUseful(RosterButton.ADD)).thenReturn(true);
	}

	private List<String> drawnTexts() {
		var texts = ArgumentCaptor.forClass(String.class);
		verify(g2d, atLeastOnce()).drawString(texts.capture(), anyInt(), anyInt());
		return texts.getAllValues();
	}

	@Test
	void anEmptyRoomShowsTheTitleTheLadybugCountAndTheHelp() {
		when(room.seats()).thenReturn(List.of());

		screen.draw(g2d, frame);

		assertThat(askedKeys).containsExactly("room.title", "room.ladybugs", "room.needLadybug", "room.join");
	}

	@Test
	void aRoomThatCanLaunchSaysSo() {
		when(room.seats()).thenReturn(List.of());
		when(room.canLaunch()).thenReturn(true);

		screen.draw(g2d, frame);

		assertThat(askedKeys).contains("room.launch").doesNotContain("room.needLadybug");
	}

	@Test
	void aSeatShowsTheCharacterAndTheDeviceInTheGameStyle() {
		when(room.seats()).thenReturn(List.of(new Seat(InputSource.KEYBOARD_ZQSD, "Zorg", false)));

		screen.draw(g2d, frame);

		assertThat(drawnTexts()).contains("zORG", "room.device.KEYBOARD_ZQSD");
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
	void theOrganizerIsDrawnInYellowAndTheOthersInWhite() {
		when(room.seats()).thenReturn(List.of(new Seat(InputSource.KEYBOARD_ARROWS, null, true),
		        new Seat(InputSource.KEYBOARD_ZQSD, null, false)));

		screen.draw(g2d, frame);

		var colors = ArgumentCaptor.forClass(Color.class);
		verify(g2d, atLeastOnce()).setColor(colors.capture());
		assertThat(colors.getAllValues()).contains(Color.yellow, Color.white);
	}

	@Test
	void theRosterButtonsAreLitWhenPressedAndGrayWhenUseless() {
		when(room.seats()).thenReturn(List.of());
		when(room.isLit(RosterButton.ADD)).thenReturn(true);

		screen.draw(g2d, frame);

		var colors = ArgumentCaptor.forClass(Color.class);
		verify(g2d, atLeastOnce()).setColor(colors.capture());
		assertThat(colors.getAllValues()).contains(Color.yellow, Color.gray);
	}
}
