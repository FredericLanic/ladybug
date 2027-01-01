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
package com.kycox.game.libgdx.scene;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;

import java.nio.file.Path;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.kycox.game.constant.sounds.Sounds;
import com.kycox.game.input.InputSource;
import com.kycox.game.libgdx.BundleMessages;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.tools.Position;

/** Une vraie partie, à une heure choisie par le test. */
class GameSessionTest {
	@TempDir
	private Path directory;

	private long now;

	private GameSession session() {
		return new GameSession(directory, directory, new BundleMessages(Locale.FRANCE), () -> now);
	}

	/** Une session dont le joueur a touché l'écran d'accueil. */
	private GameSession startedSession() {
		var session = session();
		var beat = 0;
		do {
			run(session, 1);
		} while (++beat < 400 && !invites(session, "commencer"));
		session.confirm();
		return session;
	}

	private static boolean invites(GameSession session, String verb) {
		return session.scene().labels().stream()
		        .anyMatch(label -> label.text().equals("Touchez ou Entrée pour " + verb));
	}

	private void run(GameSession session, int beats) {
		for (var beat = 0; beat < beats; beat++) {
			session.update();
			now += TimeUnit.MILLISECONDS.toNanos(GameMainConstants.PACE);
		}
	}

	private static Picture ladybugOf(Scene scene) {
		return scene.pictures().stream().filter(picture -> picture.path().startsWith("ladybug/")).findFirst()
		        .orElseThrow();
	}

	@Test
	@DisplayName("la première partie commence avec trois vies")
	void theFirstGameStartsWithThreeLives() {
		var session = startedSession();

		run(session, 200);

		assertThat(session.scene().labels().get(0).text()).contains("Niveau 1", "Vies 3");
	}

	@Test
	@DisplayName("la partie démarre seule, et Ladybug suit la flèche")
	void theGameStartsAndFollowsTheArrow() {
		var session = startedSession();
		run(session, 200);
		var start = ladybugOf(session.scene());

		for (var direction : new Position[] { GameMainConstants.POINT_LEFT,
		        GameMainConstants.POINT_UP, GameMainConstants.POINT_RIGHT, GameMainConstants.POINT_DOWN }) {
			session.turn(direction, InputSource.KEYBOARD_ARROWS);
			run(session, 10);
		}

		assertThat(session.scene().labels()).extracting(Label::text).first().asString().contains("Niveau 1")
		        .doesNotContain("Score 0 ");
		assertThat(ladybugOf(session.scene())).isNotEqualTo(start);
	}

	@Test
	@DisplayName("relancer pendant une partie ne change rien ; après elle, une nouvelle commence")
	void restartOnlyOnceTheGameIsOver() {
		var session = startedSession();
		run(session, 200);
		var before = session.scene().labels().get(0);

		session.restart();
		run(session, 1);
		assertThat(session.scene().labels().get(0)).isEqualTo(before);

		// sans ordre, les fantômes finissent par prendre toutes les vies
		for (var beat = 0; beat < 40_000 && !isWaiting(session); beat++) {
			run(session, 1);
		}
		assertThat(isWaiting(session)).isTrue();
		session.restart();
		run(session, 2);
		assertThat(isWaiting(session)).isFalse();
	}

	@Test
	@DisplayName("la croix dirige Ladybug")
	void theCrossSteersTheLadybug() {
		var session = startedSession();
		session.touchPad().layout(720, 768, 1557);
		run(session, 200);
		var start = ladybugOf(session.scene());
		var touch = new TouchCommands(session);

		// à gauche, à droite puis en haut du centre de la croix
		for (var arm : new Point[] { new Point(240, 1162), new Point(480, 1162), new Point(360, 1042) }) {
			touch.press(arm);
			touch.release();
			run(session, 10);
		}

		assertThat(ladybugOf(session.scene())).isNotEqualTo(start);
	}

	@Test
	@DisplayName("la partie finie, un toucher en lance une autre ; sur une icône, il n'en lance pas")
	void aTapStartsAgain() {
		var session = startedSession();
		session.touchPad().layout(720, 768, 1557);
		var touch = new TouchCommands(session);
		run(session, 200);
		for (var beat = 0; beat < 40_000 && !isWaiting(session); beat++) {
			run(session, 1);
		}
		// l'icône du son
		touch.press(new Point(638.5f, 1162));
		run(session, 2);
		assertThat(isWaiting(session)).isTrue();

		touch.press(new Point(100, 100));
		run(session, 2);
		assertThat(isWaiting(session)).as("rien tant que le doigt n'est pas levé").isTrue();

		touch.release();
		run(session, 2);
		assertThat(isWaiting(session)).isFalse();
	}

	@Test
	@DisplayName("en pause, rien ne bouge, décompte compris ; à la reprise, la partie continue d'où elle était")
	void aPauseFreezesEverything() {
		for (var beatsBefore : new int[] { 40, 200 }) {
			var session = startedSession();
			run(session, beatsBefore);
			var before = session.scene();

			session.pause();
			var paused = session.scene();
			now += TimeUnit.HOURS.toNanos(1);
			run(session, 20);

			assertThat(session.isPaused()).isTrue();
			assertThat(session.scene()).isEqualTo(paused);
			assertThat(paused.labels()).extracting(Label::text).contains("Pause : touchez pour reprendre");
			assertThat(paused.pictures()).isEqualTo(before.pictures());

			session.resume();
			assertThat(session.scene().pictures()).isEqualTo(before.pictures());
		}
	}

	@Test
	@DisplayName("au lancement, la partie attend que le joueur touche l'écran")
	void theFirstGameWaitsForATouch() {
		var session = session();
		var touch = new TouchCommands(session);
		run(session, 400);

		assertThat(session.isPlaying()).isFalse();
		assertThat(invites(session, "commencer")).isTrue();

		touch.press(new Point(100, 100));
		touch.release();
		run(session, 2);

		assertThat(session.isPlaying()).isTrue();
	}

	@Test
	@DisplayName("sur l'écran d'attente, il n'y a rien à mettre en pause")
	void noPauseOutsideAGame() {
		var session = session();

		session.pause();
		session.resume();

		assertThat(session.isPaused()).isFalse();
	}

	@Test
	@DisplayName("un simple toucher reprend la partie au lever du doigt, sans diriger")
	void theResumingTouchDoesNotSteer() {
		var session = spy(startedSession());
		run(session, 200);
		var touch = new TouchCommands(session);
		session.pause();

		touch.press(new Point(300, 400));
		assertThat(session.isPaused()).isTrue();
		touch.drag(new Point(310, 400));
		touch.release();

		assertThat(session.isPaused()).isFalse();
		verify(session, never()).turn(any(), any());
	}

	@Test
	@DisplayName("un geste annulé, ou qui glisse, ne reprend pas la partie")
	void aCancelledOrSlidingGestureDoesNotResume() {
		var session = startedSession();
		run(session, 200);
		var touch = new TouchCommands(session);
		session.pause();

		touch.press(new Point(0, 400));
		touch.cancel();
		touch.release();
		assertThat(session.isPaused()).isTrue();

		touch.press(new Point(0, 400));
		touch.drag(new Point(200, 400));
		touch.release();
		assertThat(session.isPaused()).isTrue();
	}

	@Test
	@DisplayName("un geste annulé ne lance pas de nouvelle partie")
	void aCancelledGestureDoesNotStartAGame() {
		var session = startedSession();
		var touch = new TouchCommands(session);
		run(session, 200);
		for (var beat = 0; beat < 40_000 && !isWaiting(session); beat++) {
			run(session, 1);
		}

		touch.press(new Point(0, 400));
		touch.cancel();
		touch.release();
		run(session, 2);

		assertThat(isWaiting(session)).isTrue();
	}

	@Test
	@DisplayName("la pause fige aussi l'agonie")
	void aPauseFreezesTheAgony() {
		var session = startedSession();
		run(session, 200);
		for (var beat = 0; beat < 40_000 && !ladybugOf(session.scene()).path().contains("ladybugUp4"); beat++) {
			run(session, 1);
		}
		var dying = ladybugOf(session.scene());
		assertThat(dying.path()).contains("ladybugUp4");

		session.pause();
		now += TimeUnit.HOURS.toNanos(1);
		run(session, 40);
		session.resume();

		assertThat(ladybugOf(session.scene())).isEqualTo(dying);
	}

	@Test
	@DisplayName("la partie fait entendre son début de niveau, et la pause suspend le son")
	void theGameIsHeard() {
		var session = startedSession();
		var output = mock(SoundOutput.class);
		session.audio().connect(output, MutePreference.forgetful());
		run(session, 200);

		session.pause();
		session.resume();

		verify(output, atLeastOnce()).play(Sounds.GAME_BEGIN_LEVEL);
		verify(output).pause();
		verify(output).resume();
	}

	private static boolean isWaiting(GameSession session) {
		return invites(session, "rejouer");
	}
}
