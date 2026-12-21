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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.awt.Graphics2D;

import org.junit.jupiter.api.Test;

import com.kycox.game.preferences.LocalPreferences;
import com.kycox.game.tools.GameMainConstants;

/** La présentation : la poursuite et le menu ensemble, l'aide à leur place. */
class PresentationScreenTest {
	private final Graphics2D g2d = mock(Graphics2D.class);
	private final ScreenFrame frame = mock(ScreenFrame.class);
	private final BodiesDrawing bodies = mock(BodiesDrawing.class);
	private final CenteredText text = mock(CenteredText.class);
	private final ScreenMessages messages = mock(ScreenMessages.class);
	private final LocalPreferences preferences = new LocalPreferences();
	private final MenuScreen menuScreen = mock(MenuScreen.class);
	private final ChaseStrip chaseStrip = mock(ChaseStrip.class);
	private final PresentationScreen screen = new PresentationScreen(bodies, text, messages, preferences, menuScreen,
	        chaseStrip);

	PresentationScreenTest() {
		when(frame.middleY()).thenReturn(500);
		when(messages.all(any())).thenReturn(new String[] { "aide" });
	}

	@Test
	void theMenuNeedsNoMazeBehindIt() {
		assertThat(screen.showsMaze()).isFalse();
	}

	@Test
	void anotherScreenShowsTheMazeByDefault() {
		GameScreen other = (graphics, anyFrame) -> {
		};

		assertThat(other.showsMaze()).isTrue();
	}

	@Test
	void theMenuIsDrawnWithTheChaseAboveIt() {
		screen.draw(g2d, frame);

		verify(chaseStrip).draw(g2d, frame, 500 - 9 * GameMainConstants.BLOCK_SIZE);
		verify(menuScreen).draw(g2d, frame);
	}

	@Test
	void noGhostWandersBehindTheMenuOutsideDebugMode() {
		screen.draw(g2d, frame);

		verify(bodies, never()).drawGhosts(any(), any());
	}

	@Test
	void inDebugModeTheGhostsAndTheirCirclesComeBackBehindTheMenu() {
		preferences.toggleDebugMode();

		screen.draw(g2d, frame);

		verify(bodies).drawGhosts(g2d, frame);
	}

	@Test
	void theChaseNeverStartsAboveTheScreen() {
		when(frame.middleY()).thenReturn(100);

		screen.draw(g2d, frame);

		verify(chaseStrip).draw(g2d, frame, 0);
	}

	@Test
	void theKeyboardHelpReplacesTheMenuAndTheChase() {
		preferences.setShowHelpForKeys(true);

		screen.draw(g2d, frame);

		verify(text).spreadLines(g2d, frame, "aide");
		verify(menuScreen, never()).draw(any(), any());
		verify(chaseStrip, never()).draw(any(), any(), anyInt());
	}

	@Test
	void theXboxHelpReplacesTheMenuAndTheChase() {
		preferences.setShowHelpForXboxes(true);

		screen.draw(g2d, frame);

		verify(text).spreadLines(g2d, frame, "aide");
		verify(menuScreen, never()).draw(any(), any());
		verify(chaseStrip, never()).draw(any(), any(), anyInt());
	}
}
