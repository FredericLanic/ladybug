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

import static com.kycox.game.tools.GameMainConstants.POINT_RIGHT;
import static com.kycox.game.tools.GameMainConstants.POINT_UP;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.concurrent.atomic.AtomicBoolean;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;


class TouchControlTest {
	private static final float GAME_HEIGHT = 768;
	/** L'écran du A06, sous l'encoche. */
	private static final float PHONE_HEIGHT = 1557;

	@Test
	@DisplayName("sur la croix, la place du doigt donne la direction ; ni le centre ni le lointain")
	void theCrossHasEdges() {
		var cross = new DirectionCross(new Point(360, 1000));

		assertThat(cross.press(new Point(360 + DirectionCross.DEAD_ZONE, 1000))).isEmpty();
		assertThat(cross.press(new Point(360 + DirectionCross.REACH + 1, 1000))).isEmpty();
		assertThat(cross.press(new Point(360 + DirectionCross.REACH, 1000))).contains(POINT_RIGHT);
		assertThat(cross.press(new Point(360, 900))).contains(POINT_UP);
	}

	@Test
	@DisplayName("le bras touché s'éclaire jusqu'au lever du doigt")
	void thePressedArmLightsUp() {
		var cross = new DirectionCross(new Point(360, 1000));
		var idle = cross.drawing();

		cross.press(new Point(500, 1000));
		assertThat(cross.drawing()).isNotEqualTo(idle);

		cross.release();
		assertThat(cross.drawing()).isEqualTo(idle);
	}

	private final AtomicBoolean paused = new AtomicBoolean();
	private final GameAudio audio = new GameAudio(sound -> 0);
	private final TouchPad pad = new TouchPad(audio, paused::get, () -> paused.set(!paused.get()));

	/** Le centre des icônes, de part et d'autre de la croix, sur le A06. */
	private static final Point PAUSE = new Point(81.5f, (GAME_HEIGHT + PHONE_HEIGHT) / 2);
	private static final Point SOUND = new Point(720 - 81.5f, (GAME_HEIGHT + PHONE_HEIGHT) / 2);

	@Test
	@DisplayName("l'icône de droite coupe et remet le son, et son dessin le montre")
	void theSoundIconMutes() {
		pad.layout(720, GAME_HEIGHT, PHONE_HEIGHT);
		var audible = pad.drawing();

		assertThat(pad.pressButtonAt(SOUND)).isTrue();
		assertThat(audio.isMuted()).isTrue();
		assertThat(pad.drawing()).isNotEqualTo(audible);

		assertThat(pad.pressButtonAt(SOUND)).isTrue();
		assertThat(pad.drawing()).isEqualTo(audible);
		assertThat(pad.pressButtonAt(new Point(100, 100))).isFalse();
	}

	@Test
	@DisplayName("l'icône de gauche met en pause, puis montre la reprise")
	void thePauseIconPauses() {
		pad.layout(720, GAME_HEIGHT, PHONE_HEIGHT);
		var playing = pad.drawing();

		assertThat(pad.pressButtonAt(PAUSE)).isTrue();

		assertThat(paused).isTrue();
		assertThat(pad.drawing()).isNotEqualTo(playing);
	}

	@Test
	@DisplayName("sans place sous le jeu, rien à toucher ni à dessiner")
	void noRoomNoControls() {
		pad.layout(720, GAME_HEIGHT, GAME_HEIGHT);

		assertThat(pad.drawing()).isEmpty();
		assertThat(pad.pressButtonAt(SOUND)).isFalse();
		assertThat(pad.press(new Point(500, 1000))).isEmpty();
		pad.release();
	}
}
