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

import static com.kycox.game.tools.GameMainConstants.POINT_DOWN;
import static com.kycox.game.tools.GameMainConstants.POINT_LEFT;
import static com.kycox.game.tools.GameMainConstants.POINT_RIGHT;
import static com.kycox.game.tools.GameMainConstants.POINT_UP;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.Locale;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.libgdx.BundleMessages;

class TouchControlTest {
	private static final float GAME_HEIGHT = 768;
	/** L'écran du A06, sous l'encoche. */
	private static final float PHONE_HEIGHT = 1557;

	@Test
	@DisplayName("sous le seuil, un mouvement n'est pas un ordre")
	void aTremorIsNotAnOrder() {
		var swipe = new SwipeGesture();
		swipe.press(new Point(100, 100));

		assertThat(swipe.drag(new Point(100 + SwipeGesture.THRESHOLD - 1, 100))).isEmpty();
		assertThat(swipe.drag(new Point(100 + SwipeGesture.THRESHOLD, 100))).contains(POINT_RIGHT);
	}

	@Test
	@DisplayName("deux virages sans lever le doigt, et en diagonale l'axe le plus poussé gagne")
	void twoTurnsWithoutLiftingTheFinger() {
		var swipe = new SwipeGesture();
		assertThat(swipe.press(new Point(100, 100))).isEmpty();

		assertThat(swipe.drag(new Point(40, 130))).contains(POINT_LEFT);
		assertThat(swipe.drag(new Point(10, 60))).contains(POINT_UP);
		assertThat(swipe.drag(new Point(30, 120))).contains(POINT_DOWN);
	}

	@Test
	@DisplayName("le doigt levé, un glissement ne compte plus")
	void nothingAfterTheFingerLeaves() {
		var swipe = new SwipeGesture();
		swipe.press(new Point(100, 100));
		swipe.release();

		assertThat(swipe.drag(new Point(400, 100))).isEmpty();
	}

	@Test
	@DisplayName("sur la croix, la place du doigt donne la direction ; ni le centre ni le lointain")
	void theCrossHasEdges() {
		var cross = new DirectionCross(new Point(360, 1000));

		assertThat(cross.press(new Point(360 + DirectionCross.DEAD_ZONE, 1000))).isEmpty();
		assertThat(cross.press(new Point(360 + DirectionCross.REACH + 1, 1000))).isEmpty();
		assertThat(cross.press(new Point(360 + DirectionCross.REACH, 1000))).contains(POINT_RIGHT);
		assertThat(cross.drag(new Point(360, 900))).contains(POINT_UP);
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

	private static TouchPad newPad() {
		return new TouchPad(new BundleMessages(Locale.FRANCE), new GameAudio(sound -> 0));
	}

	@Test
	@DisplayName("le bouton du son coupe et remet le son, et l'écrit")
	void theSoundButtonMutes() {
		var pad = newPad();
		pad.layout(720, GAME_HEIGHT, PHONE_HEIGHT);
		var button = pad.drawing().labels().get(1);
		assertThat(button.text()).isEqualTo("Son : oui");

		assertThat(pad.pressButtonAt(new Point(button.x(), button.y()))).isTrue();
		assertThat(pad.drawing().labels().get(1).text()).isEqualTo("Son : non");

		assertThat(pad.pressButtonAt(new Point(button.x(), button.y()))).isTrue();
		assertThat(pad.drawing().labels().get(1).text()).isEqualTo("Son : oui");
		assertThat(pad.pressButtonAt(new Point(100, 100))).isFalse();
	}

	@Test
	@DisplayName("sans place sous le jeu, ni bouton ni croix, mais le glissement marche")
	void noRoomNoButton() {
		var pad = newPad();
		pad.layout(720, GAME_HEIGHT, GAME_HEIGHT);

		assertThat(pad.drawing().strokes()).isEmpty();
		assertThat(pad.pressButtonAt(new Point(360, 820))).isFalse();
		pad.press(new Point(100, 100));
		assertThat(pad.drag(new Point(200, 100))).contains(POINT_RIGHT);
	}

	@Test
	@DisplayName("la croix est la commande de départ ; le bouton passe au glissement, et en revient")
	void theButtonSwitchesControls() {
		var pad = newPad();
		pad.layout(720, GAME_HEIGHT, PHONE_HEIGHT);
		var button = pad.drawing().labels().get(0);
		assertThat(button.text()).isEqualTo("Commande : croix");
		assertThat(pad.drawing().strokes()).hasSizeGreaterThan(1);

		assertThat(pad.pressButtonAt(new Point(button.x(), button.y()))).isTrue();
		assertThat(pad.drawing().labels().get(0).text()).isEqualTo("Commande : glisser");
		assertThat(pad.drawing().strokes()).hasSize(2);
		// le choix du joueur reste quand l'écran est remis en place
		pad.layout(720, GAME_HEIGHT, PHONE_HEIGHT);
		assertThat(pad.drawing().labels().get(0).text()).isEqualTo("Commande : glisser");

		assertThat(pad.pressButtonAt(new Point(button.x(), button.y()))).isTrue();
		assertThat(pad.drawing().labels().get(0).text()).isEqualTo("Commande : croix");
	}
}
