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

import java.nio.file.Path;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.kycox.game.libgdx.BundleMessages;
import com.kycox.game.tools.GameMainConstants;

/** Une vraie partie, à une heure choisie par le test. */
class GameSessionTest {
	@TempDir
	private Path directory;

	private long now;

	private GameSession session() {
		return new GameSession(directory, directory, new BundleMessages(Locale.FRANCE), () -> now);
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
		var session = session();

		run(session, 200);

		assertThat(session.scene().labels().get(0).text()).contains("Niveau 1", "Vies 3");
	}

	@Test
	@DisplayName("la partie démarre seule, et Ladybug suit la flèche")
	void theGameStartsAndFollowsTheArrow() {
		var session = session();
		run(session, 200);
		var start = ladybugOf(session.scene());

		for (var direction : new com.kycox.game.tools.Position[] { GameMainConstants.POINT_LEFT,
		        GameMainConstants.POINT_UP, GameMainConstants.POINT_RIGHT, GameMainConstants.POINT_DOWN }) {
			session.turn(direction);
			run(session, 10);
		}

		assertThat(session.scene().labels()).extracting(Label::text).first().asString().contains("Niveau 1")
		        .doesNotContain("Score 0 ");
		assertThat(ladybugOf(session.scene())).isNotEqualTo(start);
	}

	@Test
	@DisplayName("relancer pendant une partie ne change rien ; après elle, une nouvelle commence")
	void restartOnlyOnceTheGameIsOver() {
		var session = session();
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

	private static boolean isWaiting(GameSession session) {
		return session.scene().labels().stream().anyMatch(label -> label.text().equals("Entrée pour rejouer"));
	}
}
