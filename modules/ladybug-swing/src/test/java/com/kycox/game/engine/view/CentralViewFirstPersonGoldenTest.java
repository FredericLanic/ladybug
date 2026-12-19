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

import static org.mockito.Mockito.RETURNS_DEFAULTS;
import static org.mockito.Mockito.mock;

import java.awt.Graphics2D;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.kycox.game.body.ghost.Ghost.MoveStyle;
import com.kycox.game.body.ghost.GhostColor;
import com.kycox.game.constant.ghost.GhostStatus;
import com.kycox.game.constant.ladybug.LadybugStatus;
import com.kycox.game.constant.level.LevelRendering;
import com.kycox.game.engine.controller.KeyboardController;
import com.kycox.game.engine.event.EventGameModel;
import com.kycox.game.engine.message.LadybugMessagesBundle;
import com.kycox.game.engine.view.ghost.GhostView;
import com.kycox.game.engine.view.ladybug.LadybugDyingView;
import com.kycox.game.engine.view.ladybug.LadybugView;
import com.kycox.game.engine.view.map.LampVeil;
import com.kycox.game.engine.view.map.MazeTheme;
import com.kycox.game.engine.view.map.ScreenBlockView;
import com.kycox.game.preferences.LocalPreferences;
import com.kycox.game.snapshot.GameSnapshot;
import com.kycox.game.snapshot.GhostSnapshot;
import com.kycox.game.snapshot.LadybugSnapshot;
import com.kycox.game.testutil.GoldenMaster;
import com.kycox.game.testutil.Mazes;
import com.kycox.game.testutil.Snapshots;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.tools.Position;

/**
 * Golden master de la vue à la première personne (étape F) : murs, fantômes vus
 * des yeux de Ladybug et plan, coordonnées comprises, comparés à la référence
 * {@code central-view-first-person}.
 */
class CentralViewFirstPersonGoldenTest {
	private static final int SIZE = 200;
	private static final int BLOCK = GameMainConstants.BLOCK_SIZE;

	@Test
	@DisplayName("la vue à la première personne garde exactement ses appels de dessin")
	void theFirstPersonViewKeepsItsDrawingCalls() {
		var journal = new StringBuilder();
		record(journal, "vers la droite", GameMainConstants.POINT_RIGHT);
		record(journal, "vers le haut", GameMainConstants.POINT_UP);

		GoldenMaster.assertMatches("central-view-first-person", journal.toString());
	}

	private static void record(StringBuilder journal, String title, Position viewDirection) {
		var preferences = new LocalPreferences();
		preferences.toggleFpsView();
		var view = new CentralView(mock(GhostView.class), mock(KeyboardController.class), mock(LadybugDyingView.class),
		        mock(LadybugView.class), mock(ScreenBlockView.class), mock(LadybugMessagesBundle.class), preferences,
		        MazeTheme.defaults(), mock(LampVeil.class));
		view.setSize(SIZE, SIZE);
		view.onApplicationEvent(new EventGameModel(new Object(), snapshot(viewDirection)));
		journal.append("== ").append(title).append('\n');

		view.paintComponent(recordingGraphics(journal, "vue"));
	}

	/** Un dessin qui écrit chaque appel ; les copies (le plan, les fantômes) écrivent dans le même journal. */
	private static Graphics2D recordingGraphics(StringBuilder journal, String origin) {
		return mock(Graphics2D.class, call -> {
			DrawingJournal.describe(journal, origin, call, Map.of());
			return "create".equals(call.getMethod().getName()) ? recordingGraphics(journal, "copie")
			        : RETURNS_DEFAULTS.answer(call);
		});
	}

	/** Ladybug au centre d'une pièce de 5 × 5 cases, un fantôme de chaque côté, dont un effrayé. */
	private static GameSnapshot snapshot(Position viewDirection) {
		var ladybug = new LadybugSnapshot("Ladybug", new Position(2 * BLOCK, 2 * BLOCK), new Position(2, 2),
		        viewDirection, LadybugStatus.NORMAL, 3, false, 0, false, false, 0);
		var ghosts = List.of(ghost(new Position(4, 2), GhostColor.RED, GhostStatus.NORMAL),
		        ghost(new Position(2, 0), GhostColor.PINK, GhostStatus.SCARED));
		var base = Snapshots.inGame(ladybug, ghosts);
		return new GameSnapshot(base.status(), base.numLevel(), base.score(), base.nbrPlayers(), ladybug, base.ghosts(),
		        Mazes.emptyRoom(5), false, LevelRendering.LINES_RENDERING, base.scoreMessages(), base.sounds(),
		        base.lobby());
	}

	private static GhostSnapshot ghost(Position block, GhostColor color, GhostStatus status) {
		var position = new Position(block.x() * BLOCK, block.y() * BLOCK);
		return new GhostSnapshot("Krok", color, position, block, GameMainConstants.POINT_ZERO, status, true, 3, false,
		        false, false, 0, MoveStyle.MOVE_DEFAULT, 0, null);
	}
}
