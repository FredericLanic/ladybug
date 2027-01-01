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
package com.kycox.game.engine.view.intro;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.awt.Color;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicLong;

import javax.swing.JRootPane;
import javax.swing.RootPaneContainer;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.engine.view.ladybug.LadybugView;
import com.kycox.game.presentation.intro.IntroMusic;
import com.kycox.game.presentation.intro.IntroTimeline;

/** La vitre de l'intro : elle joue une fois, se passe d'un geste, et lance la suite. Le temps est tenu par le test. */
class IntroViewTest {
	private static final long STARTED_AT = 50_000;

	private final AtomicLong now = new AtomicLong(STARTED_AT);
	private final Runnable next = mock(Runnable.class);
	private final IntroMusic music = mock(IntroMusic.class);
	private final IntroView intro = new IntroView(mock(LadybugView.class), music, now::get);

	@AfterEach
	void stopTheTimer() throws Exception {
		onSwing(() -> release(KeyEvent.VK_SPACE));
	}

	/** Le timer de l'intro bat sur le fil Swing : tout s'y passe, sans qu'il puisse s'en mêler. */
	private static void onSwing(Runnable action) throws Exception {
		SwingUtilities.invokeAndWait(action);
	}

	/** Les écouteurs sont appelés directement : sans fenêtre, Swing ne livre les touches à personne. */
	private void press(int keyCode) {
		var event = new KeyEvent(intro, KeyEvent.KEY_PRESSED, 0, 0, keyCode, KeyEvent.CHAR_UNDEFINED);
		Arrays.stream(intro.getKeyListeners()).forEach(listener -> listener.keyPressed(event));
	}

	private void release(int keyCode) {
		var event = new KeyEvent(intro, KeyEvent.KEY_RELEASED, 0, 0, keyCode, KeyEvent.CHAR_UNDEFINED);
		Arrays.stream(intro.getKeyListeners()).forEach(listener -> listener.keyReleased(event));
	}

	@Test
	@DisplayName("La musique accompagne l'intro et s'arrête avec elle")
	void theMusicFollowsTheIntro() {
		intro.play(next);
		verify(music).play();

		now.set(STARTED_AT + IntroTimeline.END);
		intro.showNextImage();

		verify(music).stop();
	}

	@Test
	@DisplayName("Elle se pose devant le contenu de la fenêtre")
	void itCoversTheWindow() {
		var window = mock(RootPaneContainer.class);
		intro.setVisible(false);

		intro.cover(window);

		verify(window).setGlassPane(intro);
		assertThat(intro.isVisible()).isTrue();
	}

	@Test
	@DisplayName("La suite attend la fin de l'intro, puis elle est lancée une seule fois")
	void theGameStartsOnceAtTheEnd() throws Exception {
		onSwing(() -> {
			intro.play(next);
			now.set(STARTED_AT + IntroTimeline.END - 1);
			intro.showNextImage();
			verify(next, never()).run();

			now.set(STARTED_AT + IntroTimeline.END);
			intro.showNextImage();
			intro.showNextImage();
			release(KeyEvent.VK_ENTER);
		});

		verify(next, times(1)).run();
		assertThat(intro.isVisible()).isFalse();
	}

	@Test
	@DisplayName("Une touche la passe quand on la relâche, pas avant : sa répétition n'ira pas au menu")
	void aKeySkipsItOnRelease() throws Exception {
		onSwing(() -> {
			intro.play(next);
			press(KeyEvent.VK_ENTER);
			press(KeyEvent.VK_ENTER);
			verify(next, never()).run();

			release(KeyEvent.VK_ENTER);
		});

		verify(next).run();
		assertThat(intro.isVisible()).isFalse();
	}

	@Test
	@DisplayName("Un clic la passe aussi")
	void aClickSkipsIt() throws Exception {
		onSwing(() -> {
			intro.play(next);
			intro.dispatchEvent(new MouseEvent(intro, MouseEvent.MOUSE_RELEASED, 0, 0, 5, 5, 1, false,
			        MouseEvent.BUTTON1));
		});

		verify(next).run();
	}

	@Test
	@DisplayName("Une touche avant le début ne lance rien")
	void nothingHappensBeforeItPlays() throws Exception {
		onSwing(() -> release(KeyEvent.VK_ENTER));

		verify(next, never()).run();
	}

	@Test
	@DisplayName("Elle dessine l'instant présent, sur toute sa surface")
	void itPaintsThePresentMoment() throws Exception {
		var image = new BufferedImage(400, 300, BufferedImage.TYPE_INT_RGB);
		onSwing(() -> {
			new JRootPane().setGlassPane(intro);
			intro.setSize(400, 300);
			intro.play(next);
			now.set(STARTED_AT + 1300);
			intro.showNextImage();
			intro.paint(image.createGraphics());
		});

		assertThat(image.getRGB(0, 0)).isEqualTo(Color.WHITE.getRGB());
		assertThat(image.getRGB(399, 299)).isEqualTo(Color.WHITE.getRGB());
		var ink = StudioLogo.INK.getRGB();
		assertThat(image.getRGB(0, 0, 400, 300, null, 0, 400)).as("le logo est là").contains(ink);
	}
}
