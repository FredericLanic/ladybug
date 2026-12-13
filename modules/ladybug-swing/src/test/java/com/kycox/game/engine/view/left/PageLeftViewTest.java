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
package com.kycox.game.engine.view.left;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.body.ghost.Ghost.MoveStyle;
import com.kycox.game.body.ghost.GhostColor;
import com.kycox.game.constant.ghost.GhostStatus;
import com.kycox.game.constant.ladybug.LadybugStatus;
import com.kycox.game.engine.event.EventGameModel;
import com.kycox.game.preferences.LocalPreferences;
import com.kycox.game.snapshot.GhostSnapshot;
import com.kycox.game.snapshot.LadybugSnapshot;
import com.kycox.game.tools.Position;
import com.kycox.game.testutil.Snapshots;

/**
 * Le panneau de gauche : il reste noir, et n'affiche les informations de Ladybug et
 * des fantômes que si le mode debug est allumé (7F-0 : la bande est plus étroite, le
 * texte est raccourci pour y tenir).
 */
class PageLeftViewTest {
	private static final int WIDTH = 231;
	private static final int HEIGHT = 600;
	private static final Position ORIGIN = new Position(0, 0);

	private static BufferedImage paint(boolean debug, boolean withSnapshot) {
		var preferences = new LocalPreferences();
		if (debug) {
			preferences.toggleDebugMode();
		}
		var view = new PageLeftView(preferences);
		view.setSize(WIDTH, HEIGHT);
		if (withSnapshot) {
			var snapshot = Snapshots.inGame(Snapshots.ladybug(false, false),
			        List.of(Snapshots.humanGhost(false, false)));
			view.onApplicationEvent(new EventGameModel(new Object(), snapshot));
		}
		var image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
		var graphics = image.createGraphics();
		view.paintComponent(graphics);
		graphics.dispose();
		return image;
	}

	private static long nonBlackPixels(BufferedImage image) {
		var count = 0L;
		for (var y = 0; y < image.getHeight(); y++) {
			for (var x = 0; x < image.getWidth(); x++) {
				if ((image.getRGB(x, y) & 0xFFFFFF) != 0) {
					count++;
				}
			}
		}
		return count;
	}

	@Test
	@DisplayName("avec le mode debug, les informations de Ladybug et du fantôme sont écrites")
	void debugModeWritesTheInformation() {
		assertThat(nonBlackPixels(paint(true, true))).isPositive();
	}

	/** Un fantôme du mode debug, avec sa vitesse et sa façon de bouger. */
	private static GhostSnapshot ghost(int speedIndex, MoveStyle moveStyle) {
		return new GhostSnapshot("Blub", GhostColor.CYAN, ORIGIN, ORIGIN, ORIGIN, GhostStatus.NORMAL, true, 3, false,
		        false, false, speedIndex, moveStyle, 0, null);
	}

	private static boolean hasColor(BufferedImage image, Color color) {
		for (var y = 0; y < image.getHeight(); y++) {
			for (var x = 0; x < image.getWidth(); x++) {
				if ((image.getRGB(x, y) & 0xFFFFFF) == (color.getRGB() & 0xFFFFFF)) {
					return true;
				}
			}
		}
		return false;
	}

	@Test
	@DisplayName("en mode debug, la vitesse d'un fantôme est colorée selon son écart avec Ladybug")
	void ghostSpeedIsColoredByItsGapWithLadybug() {
		var preferences = new LocalPreferences();
		preferences.toggleDebugMode();
		var view = new PageLeftView(preferences);
		view.setSize(WIDTH, HEIGHT * 2);
		var ladybug = new LadybugSnapshot("Ladybug", ORIGIN, ORIGIN, ORIGIN, LadybugStatus.NORMAL, 3, false, 3, false,
		        false, 0);
		// écart de 1 : orange ; écart de 2 : jaune ; écart de 3 : blanc ; MOVE_TO : style en rouge
		var ghosts = List.of(ghost(2, MoveStyle.MOVE_DEFAULT), ghost(1, MoveStyle.MOVE_DEFAULT),
		        ghost(0, MoveStyle.MOVE_TO));
		view.onApplicationEvent(new EventGameModel(new Object(), Snapshots.inGame(ladybug, ghosts)));
		var image = new BufferedImage(WIDTH, HEIGHT * 2, BufferedImage.TYPE_INT_RGB);
		var graphics = image.createGraphics();
		view.paintComponent(graphics);
		graphics.dispose();

		assertThat(hasColor(image, Color.ORANGE)).isTrue();
		assertThat(hasColor(image, Color.YELLOW)).isTrue();
		assertThat(hasColor(image, Color.RED)).isTrue();
	}

	@Test
	@DisplayName("sans le mode debug, le panneau reste entièrement noir")
	void noDebugMeansBlack() {
		assertThat(nonBlackPixels(paint(false, true))).isZero();
	}

	@Test
	@DisplayName("avant le premier battement, le panneau est noir même en mode debug")
	void blackBeforeTheFirstBeat() {
		assertThat(nonBlackPixels(paint(true, false))).isZero();
	}
}
