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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockingDetails;
import static org.mockito.Mockito.when;

import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.invocation.InvocationOnMock;

import com.kycox.game.body.ghost.Ghost.MoveStyle;
import com.kycox.game.body.ghost.GhostColor;
import com.kycox.game.constant.game.GameStatus;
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
import com.kycox.game.snapshot.CellSnapshot;
import com.kycox.game.snapshot.GameSnapshot;
import com.kycox.game.snapshot.GhostSnapshot;
import com.kycox.game.snapshot.LadybugSnapshot;
import com.kycox.game.snapshot.MazeSnapshot;
import com.kycox.game.testutil.GoldenMaster;
import com.kycox.game.engine.view.screen.ChaseStrip;
import com.kycox.game.menu.CopyFeedback;
import com.kycox.game.menu.MenuChase;
import java.util.Random;
import com.kycox.game.tools.Position;

/**
 * Golden master des écrans de {@link CentralView} (étape E) : pour chaque état
 * du jeu et chaque état de Ladybug, le journal des appels de dessin (méthode,
 * texte, image, coordonnées) doit rester celui de la référence {@code central-view-screens}.
 *
 * <p>Les coordonnées sont calculées avec des mesures de police fixes
 * ({@code LETTER_WIDTH} pixels par lettre), pour être les mêmes sur toutes les
 * machines. Les textes viennent d'un faux paquet de messages qui rend la clé
 * demandée.
 */
class CentralViewScreensGoldenTest {
	private static final Position ORIGIN = new Position(0, 0);
	private static final Image GHOST = image();
	private static final Image LADYBUG = image();
	private static final Image DYING_LADYBUG = image();
	/** Mesures de police fixes : chaque lettre fait cette largeur, sur toutes les machines. */
	private static final int LETTER_WIDTH = 8;
	private static final Map<Image, String> IMAGE_NAMES = Map.of(GHOST, "fantôme", LADYBUG, "Ladybug", DYING_LADYBUG,
	        "Ladybug mourante");

	private LadybugDyingView ladybugDyingView;
	private LocalPreferences preferences;
	private CentralView view;

	@BeforeEach
	void createView() {
		var messages = mock(LadybugMessagesBundle.class);
		when(messages.getMessage(anyString())).thenAnswer(call -> call.getArgument(0));
		var ghostView = mock(GhostView.class);
		when(ghostView.getImage(any())).thenReturn(GHOST);
		var ladybugView = mock(LadybugView.class);
		when(ladybugView.getImage(any(), any())).thenReturn(LADYBUG);
		when(ladybugView.getStaticView(any())).thenReturn(LADYBUG);
		when(ladybugView.getChompingImage(anyInt(), any(), any())).thenReturn(LADYBUG);
		ladybugDyingView = mock(LadybugDyingView.class);
		when(ladybugDyingView.nextImage(any())).thenReturn(DYING_LADYBUG);
		preferences = new LocalPreferences();
		view = new CentralView(ghostView, mock(KeyboardController.class), ladybugDyingView, ladybugView,
		        mock(ScreenBlockView.class), messages, preferences, MazeTheme.defaults(), mock(LampVeil.class),
		        new DesktopMenu(mock(MenuActions.class), 30, 4), mock(LocalRoom.class), mock(ClientMode.class),
		        // horloge et hasard fixés : la poursuite du menu est la même à chaque essai
		        new ChaseStrip(ladybugView, new MenuChase(new Random(1)), () -> 0L),
		        new CopyFeedback(copied -> true, () -> 0L)) {
			@Override
			public FontMetrics getFontMetrics(Font font) {
				return fixedMetrics(font);
			}
		};
		view.setSize(200, 200);
	}

	@Test
	@DisplayName("chaque écran garde exactement ses appels de dessin")
	void everyScreenKeepsItsDrawingCalls() {
		var journal = new StringBuilder();
		for (var status : GameStatus.values()) {
			for (var ladybugStatus : LadybugStatus.values()) {
				journal.append(record(status + " / " + ladybugStatus, status, ladybugStatus, false));
			}
		}
		journal.append(record("aide du clavier", GameStatus.PROGRAM_PRESENTATION, LadybugStatus.NORMAL, false,
		        prefs -> prefs.setShowHelpForKeys(true)));
		journal.append(record("aide de la manette", GameStatus.PROGRAM_PRESENTATION, LadybugStatus.NORMAL, false,
		        prefs -> prefs.setShowHelpForXboxes(true)));
		journal.append(record("manette branchée", GameStatus.PROGRAM_PRESENTATION, LadybugStatus.NORMAL, false,
		        prefs -> prefs.setAtLeastOneXboxOneConnected(true)));
		journal.append(record("mode debug", GameStatus.IN_GAME, LadybugStatus.NORMAL, false,
		        LocalPreferences::toggleDebugMode));
		journal.append(record("vie gagnée", GameStatus.IN_GAME, LadybugStatus.NORMAL, true));

		GoldenMaster.assertMatches("central-view-screens", journal.toString());
	}

	private String record(String title, GameStatus status, LadybugStatus ladybugStatus, boolean newLife) {
		return record(title, status, ladybugStatus, newLife, prefs -> {
		});
	}

	/** Dessine un écran sur une nouvelle vue et rend son journal : une ligne par appel. */
	private String record(String title, GameStatus status, LadybugStatus ladybugStatus, boolean newLife,
	        Consumer<LocalPreferences> settings) {
		createView();
		settings.accept(preferences);
		var snapshot = new GameSnapshot(status, 2, 1500, 1, ladybug(ladybugStatus, newLife), List.of(ghost()), maze(),
		        false, LevelRendering.LINES_RENDERING, List.of(), List.of());
		view.onApplicationEvent(new EventGameModel(new Object(), snapshot));
		var graphics = mock(Graphics2D.class);
		when(graphics.create()).thenReturn(mock(Graphics2D.class));
		when(graphics.getFontMetrics(any())).thenAnswer(call -> fixedMetrics(call.getArgument(0)));

		view.paintComponent(graphics);

		var journal = new StringBuilder("== ").append(title).append('\n');
		describeCalls(journal, "dessin", graphics);
		describeCalls(journal, "agonie", ladybugDyingView);
		return journal.toString();
	}

	private static void describeCalls(StringBuilder journal, String origin, Object mock) {
		for (var call : mockingDetails(mock).getInvocations()) {
			DrawingJournal.describe(journal, origin, (InvocationOnMock) call, IMAGE_NAMES);
		}
	}

	/** Des mesures qui ne dépendent pas de la machine : coordonnées identiques partout. */
	private static FontMetrics fixedMetrics(Font font) {
		return new FontMetrics(font) {
			private static final long serialVersionUID = 1L;

			@Override
			public int stringWidth(String text) {
				return LETTER_WIDTH * text.length();
			}

			@Override
			public int getAscent() {
				return 2 * LETTER_WIDTH;
			}

			@Override
			public int getDescent() {
				return LETTER_WIDTH / 2;
			}
		};
	}

	private static Image image() {
		return new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
	}

	private static LadybugSnapshot ladybug(LadybugStatus status, boolean newLife) {
		return new LadybugSnapshot("Ladybug", ORIGIN, ORIGIN, ORIGIN, status, 3, newLife, 0, false, false, 1000);
	}

	private static GhostSnapshot ghost() {
		return new GhostSnapshot("Krok", GhostColor.RED, ORIGIN, ORIGIN, ORIGIN, GhostStatus.NORMAL, true, 3, false,
		        false, false, 0, MoveStyle.MOVE_TO, 40, new Position(1, 1));
	}

	/** Un labyrinthe de 2 × 2 cases vides. */
	private static MazeSnapshot maze() {
		var cell = new CellSnapshot(ORIGIN, false, false, false, false, false, false, false, false, false, -1);
		return new MazeSnapshot(1, 2, 2, List.of(cell, cell, cell, cell));
	}
}
