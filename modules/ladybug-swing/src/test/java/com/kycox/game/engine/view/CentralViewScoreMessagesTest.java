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
package com.kycox.game.engine.view;

import com.kycox.game.engine.controller.ClientMode;
import com.kycox.game.engine.controller.LocalRoom;
import com.kycox.game.menu.DesktopMenu;
import com.kycox.game.menu.MenuActions;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.engine.controller.KeyboardController;
import com.kycox.game.engine.message.LadybugMessagesBundle;
import com.kycox.game.engine.event.EventGameModel;
import com.kycox.game.snapshot.MessageType;
import com.kycox.game.engine.view.ghost.GhostView;
import com.kycox.game.engine.view.ladybug.LadybugDyingView;
import com.kycox.game.engine.view.ladybug.LadybugView;
import com.kycox.game.engine.view.map.LampVeil;
import com.kycox.game.engine.view.map.MazeTheme;
import com.kycox.game.engine.view.map.ScreenBlockView;
import com.kycox.game.preferences.LocalPreferences;
import com.kycox.game.snapshot.GameSnapshot;
import com.kycox.game.snapshot.ScoreMessageSnapshot;
import com.kycox.game.testutil.Snapshots;
import com.kycox.game.tools.Position;

/**
 * Messages de points : comme « +1 VIE », ils montent et s'effacent pendant leur affichage.
 */
class CentralViewScoreMessagesTest {
	private static final int SIZE = 200;
	private static final Position AT = new Position(10, 150);

	private CentralView view;

	@BeforeEach
	void createView() {
		view = new CentralView(mock(GhostView.class), mock(KeyboardController.class), mock(LadybugDyingView.class),
		        mock(LadybugView.class), mock(ScreenBlockView.class),
		        mock(LadybugMessagesBundle.class, call -> call.getMethod().getReturnType() == String.class ? "x" : null),
		        new LocalPreferences(), MazeTheme.defaults(), mock(LampVeil.class),
		        new DesktopMenu(mock(MenuActions.class), 30, 4), mock(LocalRoom.class), mock(ClientMode.class));
		view.setSize(SIZE, SIZE);
		view.setBackground(Color.BLACK);
	}

	/** Dessine la vue avec ce message (ou sans message si {@code progress} est négatif). */
	private BufferedImage paint(double progress) {
		var base = Snapshots.inGame(Snapshots.ladybugWithNewLife(false), List.of());
		var messages = progress < 0 ? List.<ScoreMessageSnapshot>of()
		        : List.of(new ScoreMessageSnapshot(AT, "200", MessageType.POINT, progress));
		var snapshot = new GameSnapshot(base.status(), base.numLevel(), base.score(), base.nbrPlayers(),
		        base.ladybugs().getFirst(), base.ghosts(), base.maze(), false, base.levelRendering(), messages, base.sounds());
		view.onApplicationEvent(new EventGameModel(new Object(), snapshot));
		var image = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_RGB);
		var graphics = image.createGraphics();
		view.paintComponent(graphics);
		graphics.dispose();
		return image;
	}

	/** Les pixels que le message a ajoutés : l'écart avec la même vue sans message. */
	private int[][] addedBy(double progress) {
		var without = paint(-1);
		var with = paint(progress);
		var added = new int[SIZE][SIZE];
		for (var y = 0; y < SIZE; y++) {
			for (var x = 0; x < SIZE; x++) {
				added[y][x] = Math.abs((with.getRGB(x, y) & 255) - (without.getRGB(x, y) & 255));
			}
		}
		return added;
	}

	/** Ligne du pixel le plus haut ajouté par le message (-1 si rien). */
	private static int topRow(int[][] added) {
		for (var y = 0; y < SIZE; y++) {
			for (var x = 0; x < SIZE; x++) {
				if (added[y][x] > 0) {
					return y;
				}
			}
		}
		return -1;
	}

	/** Écart le plus fort ajouté par le message : son éclat. */
	private static int brightest(int[][] added) {
		var best = 0;
		for (var row : added) {
			for (var value : row) {
				best = Math.max(best, value);
			}
		}
		return best;
	}

	@Test
	@DisplayName("le message monte pendant son affichage")
	void messageRises() {
		var start = topRow(addedBy(0));
		var middle = topRow(addedBy(0.5));

		assertThat(start).isPositive();
		assertThat(middle).isLessThan(start);
	}

	@Test
	@DisplayName("le message s'efface : net au départ, à moitié au milieu, invisible à la fin")
	void messageFades() {
		var start = brightest(addedBy(0));
		var middle = brightest(addedBy(0.5));

		assertThat(start).isGreaterThan(200);
		assertThat(middle).isBetween(start / 3, start * 3 / 4);
		assertThat(topRow(addedBy(1.0))).isEqualTo(-1);
	}
}
