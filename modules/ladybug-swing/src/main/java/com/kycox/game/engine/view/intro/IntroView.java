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

import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.Serial;
import java.util.Optional;
import java.util.function.LongSupplier;

import javax.swing.JComponent;
import javax.swing.RootPaneContainer;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

import org.springframework.beans.factory.annotation.Autowired;

import com.kycox.game.engine.view.ladybug.LadybugView;
import com.kycox.game.launcher.GuiComponent;
import com.kycox.game.presentation.intro.IntroMusic;
import com.kycox.game.presentation.intro.IntroTimeline;

/**
 * L'intro du studio, jouée une fois au lancement, sur une vitre posée devant la fenêtre du jeu. Une touche ou un clic
 * la passe.
 *
 * <p>C'est le relâchement qui la passe, pas l'appui : une touche gardée enfoncée se répète, et la répétition irait
 * au menu, où Entrée lancerait une partie.
 */
@GuiComponent
public class IntroView extends JComponent {
	@Serial
	private static final long serialVersionUID = 1L;
	private static final int MILLIS_BETWEEN_IMAGES = 16;

	private final transient IntroScene scene;
	/** L'horloge, en millisecondes. */
	private final transient LongSupplier clock;
	private final transient IntroMusic music;
	private final Timer timer = new Timer(MILLIS_BETWEEN_IMAGES, event -> showNextImage());
	private transient Runnable whenOver = () -> {
	};
	private long startedAt;
	private long time;

	@Autowired
	public IntroView(LadybugView ladybug, IntroMusic music) {
		this(ladybug, music, () -> System.nanoTime() / 1_000_000);
	}

	/** @param clock l'horloge, en millisecondes ; passée en paramètre pour que les tests la fixent */
	IntroView(LadybugView ladybug, IntroMusic music, LongSupplier clock) {
		this.music = music;
		this.scene = new IntroScene(ladybug);
		this.clock = clock;
		setFocusable(true);
		listenToTheImpatient();
	}

	/** Pose l'intro devant le contenu de la fenêtre ; à appeler avant de la montrer, pour qu'on ne voie pas le jeu. */
	public void cover(RootPaneContainer window) {
		window.setGlassPane(this);
		setVisible(true);
	}

	/**
	 * Joue l'intro depuis le début.
	 *
	 * @param whenOver la suite, appelée une seule fois : à la fin de l'intro, ou dès qu'on la passe
	 */
	public void play(Runnable whenOver) {
		this.whenOver = whenOver;
		requestFocusInWindow();
		startedAt = clock.getAsLong();
		timer.start();
		music.play();
	}

	/** Une image de plus, ou la fin. */
	void showNextImage() {
		time = clock.getAsLong() - startedAt;
		if (IntroTimeline.isOver(time)) {
			finish();
		} else {
			repaint();
		}
	}

	@Override
	protected void paintComponent(Graphics g) {
		scene.draw((Graphics2D) g, time, getWidth(), getHeight());
	}

	private void listenToTheImpatient() {
		addKeyListener(new KeyAdapter() {
			@Override
			public void keyReleased(KeyEvent event) {
				finish();
			}
		});
		addMouseListener(new MouseAdapter() {
			@Override
			public void mouseReleased(MouseEvent event) {
				finish();
			}
		});
	}

	/** Sans effet si l'intro ne joue pas : la fin et un clic peuvent arriver ensemble. */
	private void finish() {
		if (!timer.isRunning()) {
			return;
		}
		timer.stop();
		music.stop();
		setVisible(false);
		giveTheKeyboardBack();
		whenOver.run();
	}

	/** Le clavier revient à qui l'aurait eu sans l'intro : la zone de jeu. */
	private void giveTheKeyboardBack() {
		Optional.ofNullable(SwingUtilities.getWindowAncestor(this))
		        .map(window -> window.getFocusTraversalPolicy().getDefaultComponent(window))
		        .ifPresent(Component::requestFocusInWindow);
	}
}
