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
package com.kycox.game.libgdx;

import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.utils.Disposable;
import com.kycox.game.libgdx.scene.IntroFrames;
import com.kycox.game.presentation.intro.IntroMusic;

/**
 * L'intro du studio, jouée une fois au lancement. Un toucher ou une touche la passe, au relâchement : le même
 * geste ne commence pas aussi une partie.
 */
final class IntroPlayer extends InputAdapter implements Disposable {
	/** Une image en retard, au chargement, ne fait pas sauter le début. */
	private static final float LONGEST_STEP_SECONDS = 0.1f;

	private final IntroPainter painter;
	private final Runnable whenOver;
	private final IntroMusic music;
	private boolean started;
	private float seconds;
	private boolean pressed;
	private boolean over;

	IntroPlayer(IntroPainter painter, IntroMusic music, Runnable whenOver) {
		this.painter = painter;
		this.music = music;
		this.whenOver = whenOver;
	}

	boolean isPlaying() {
		return !over;
	}

	/** Une image de plus, ou la fin. */
	void play(float deltaSeconds, int width, int height) {
		var millis = (long) (seconds * 1000);
		if (IntroFrames.isOver(millis)) {
			finish();
			return;
		}
		startTheMusic();
		painter.paint(IntroFrames.at(millis), width, height);
		seconds += Math.min(deltaSeconds, LONGEST_STEP_SECONDS);
	}

	/** La musique part avec la première image, pour rester calée sur elle. */
	private void startTheMusic() {
		if (!started) {
			started = true;
			music.play();
		}
	}

	/** L'application passe au second plan : la musique se tait, elle ne reprendra pas. */
	void silence() {
		music.stop();
	}

	@Override
	public boolean touchDown(int x, int y, int pointer, int button) {
		pressed = true;
		return true;
	}

	@Override
	public boolean touchUp(int x, int y, int pointer, int button) {
		return release();
	}

	@Override
	public boolean keyDown(int keycode) {
		pressed = true;
		return true;
	}

	@Override
	public boolean keyUp(int keycode) {
		return release();
	}

	/** Seulement ce qui a été enfoncé pendant l'intro : pas le geste qui a ouvert le jeu. */
	private boolean release() {
		if (pressed) {
			finish();
		}
		return true;
	}

	private void finish() {
		if (!over) {
			dispose();
			whenOver.run();
		}
	}

	/** Libère le pinceau, que l'intro soit finie ou que le jeu ferme avant. */
	@Override
	public void dispose() {
		if (!over) {
			over = true;
			music.stop();
			painter.dispose();
		}
	}
}
