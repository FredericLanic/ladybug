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

import com.kycox.game.body.ladybug.LadybugColor;
import com.kycox.game.engine.controller.ClientMode;
import com.kycox.game.engine.controller.LocalRoom;
import com.kycox.game.input.InputSource;
import com.kycox.game.menu.DesktopMenu;
import com.kycox.game.menu.MenuActions;
import com.kycox.game.menu.MenuCommand;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockingDetails;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.kycox.game.body.ghost.Ghost.MoveStyle;
import com.kycox.game.body.ghost.GhostColor;
import com.kycox.game.tools.GameMainConstants;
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
import com.kycox.game.tools.Position;

/**
 * Les écrans de {@link CentralView} selon l'état du jeu : chaque état écrit ses
 * propres textes (accueil, aide, fin de partie…), Ladybug mourante passe par sa vue
 * d'agonie, et le mode debug ajoute les cercles d'attaque et les cibles des fantômes.
 *
 * <p>Les textes viennent d'un faux paquet de messages qui rend la clé demandée : on
 * vérifie ainsi quelle clé chaque écran affiche, sans dépendre de la langue.
 */
class CentralViewScreensTest {
	private static final Position ORIGIN = new Position(0, 0);
	private LadybugMessagesBundle messages;
	private LadybugView ladybugView;
	private GhostView ghostView;
	private LadybugDyingView ladybugDyingView;
	private LampVeil lampVeil;
	private KeyboardController keyboardController;
	private LocalPreferences preferences;
	private final ScreenBlockView blocks = mock(ScreenBlockView.class);
	private CentralView view;
	private final LocalRoom localRoom = mock(LocalRoom.class);
	private final DesktopMenu menu = new DesktopMenu(mock(MenuActions.class), 30, 4);

	@BeforeEach
	void createView() {
		messages = mock(LadybugMessagesBundle.class);
		when(messages.getMessage(anyString())).thenAnswer(call -> call.getArgument(0));
		ladybugView = mock(LadybugView.class);
		var titleImage = new java.awt.image.BufferedImage(48, 48, java.awt.image.BufferedImage.TYPE_INT_ARGB);
		when(ladybugView.getStaticView(any())).thenReturn(titleImage);
		when(ladybugView.getChompingImage(anyInt(), any(), any())).thenReturn(titleImage);
		ghostView = mock(GhostView.class);
		ladybugDyingView = mock(LadybugDyingView.class);
		lampVeil = mock(LampVeil.class);
		keyboardController = mock(KeyboardController.class);
		preferences = new LocalPreferences();
		view = new CentralView(ghostView, keyboardController, ladybugDyingView, ladybugView,
		        blocks, messages, preferences, MazeTheme.defaults(), lampVeil,
		        menu, localRoom, mock(ClientMode.class));
		view.setSize(200, 200);
	}

	/** Un labyrinthe de 2 × 2 cases vides. */
	private static MazeSnapshot maze() {
		var cell = new CellSnapshot(ORIGIN, false, false, false, false, false, false, false, false, false, -1);
		return new MazeSnapshot(1, 2, 2, List.of(cell, cell, cell, cell));
	}

	private static LadybugSnapshot ladybug(LadybugStatus status) {
		return new LadybugSnapshot("Ladybug", ORIGIN, ORIGIN, ORIGIN, status, 3, false, 0, false, false, 1000);
	}

	/** Un fantôme de l'ordinateur sur la case de Ladybug, avec un cercle d'attaque et une cible. */
	private static GhostSnapshot ghost() {
		return ghost("Krok");
	}

	private static GhostSnapshot ghost(String name) {
		return new GhostSnapshot(name, GhostColor.RED, ORIGIN, ORIGIN, ORIGIN, GhostStatus.NORMAL, true, 3, false,
		        false, false, 0, MoveStyle.MOVE_TO, 40, new Position(1, 1));
	}

	private void paint(GameStatus status, LadybugSnapshot ladybug, boolean lamp) {
		var snapshot = new GameSnapshot(status, 1, 0, 1, ladybug, List.of(ghost()), maze(), lamp,
		        LevelRendering.LINES_RENDERING, List.of(), List.of());
		view.onApplicationEvent(new EventGameModel(new Object(), snapshot));
		var graphics = new BufferedImage(200, 200, BufferedImage.TYPE_INT_RGB).createGraphics();
		view.paintComponent(graphics);
		graphics.dispose();
	}

	private void paint(GameStatus status) {
		paint(status, ladybug(LadybugStatus.NORMAL), false);
	}

	@ParameterizedTest(name = "{0} affiche « {1} »")
	@CsvSource({ "PROGRAM_STARTING, welcome", "ASK_FORCE_END_GAME, exitGame",
	        "GAME_STARTING, getReady", "LEVEL_STARTING, level",
	        "GAME_ENDING, gameOver", "GAME_END, gameOver", "LEVEL_ENDING, nextLevel",
	        "GAME_WON, victory", "GAME_WINNING, finalScore",
	        "PROGRAM_PRESENTATION, menu.solo" })
	@DisplayName("chaque état du jeu écrit son propre texte")
	void eachStatusWritesItsText(GameStatus status, String key) {
		paint(status);

		verify(messages, atLeastOnce()).getMessage(key);
	}

	@ParameterizedTest(name = "les paramètres affichent « {0} »")
	@CsvSource({ "menu.lamp", "menu.off", "menu.start.level", "menu.return" })
	void settingsWriteTheirRows(String key) {
		openMenuEntry(DesktopMenu.Entry.SETTINGS);

		paint(GameStatus.PROGRAM_PRESENTATION);

		verify(messages).getMessage(key);
	}

	@Test
	@DisplayName("la lampe allumée s'affiche dans les paramètres")
	void settingsShowTheLitLamp() {
		openMenuEntry(DesktopMenu.Entry.SETTINGS);
		menu.apply(MenuCommand.RIGHT);

		paint(GameStatus.PROGRAM_PRESENTATION);

		verify(messages).getMessage("menu.on");
	}

	@ParameterizedTest(name = "les crédits affichent « {0} »")
	@CsvSource({ "credits.author", "credits.licence", "credits.source.code", "credits.sounds", "menu.return" })
	void creditsWriteTheirLines(String key) {
		openMenuEntry(DesktopMenu.Entry.CREDITS);

		paint(GameStatus.PROGRAM_PRESENTATION);

		verify(messages).getMessage(key);
	}

	private void openMenuEntry(DesktopMenu.Entry entry) {
		while (menu.selectedEntry() != entry) {
			menu.apply(MenuCommand.DOWN);
		}
		menu.apply(MenuCommand.CONFIRM);
	}

	@Test
	@DisplayName("le menu est sur fond noir : le labyrinthe n'est pas dessiné derrière lui")
	void presentationDrawsNoMazeBehindTheMenu() {
		paint(GameStatus.PROGRAM_PRESENTATION);

		verifyNoInteractions(blocks);
	}

	@Test
	@DisplayName("une partie en cours dessine le labyrinthe")
	void aGameInProgressDrawsTheMaze() {
		paint(GameStatus.IN_GAME);

		assertThat(mockingDetails(blocks).getInvocations()).isNotEmpty();
	}

	@Test
	@DisplayName("la présentation montre l'aide du clavier quand elle est demandée")
	void presentationShowsKeyboardHelp() {
		preferences.setShowHelpForKeys(true);

		paint(GameStatus.PROGRAM_PRESENTATION);

		verify(messages).getMessage("help.keyboard.title");
		verify(messages, never()).getMessage("menu.solo");
	}

	@Test
	@DisplayName("la présentation montre l'aide de la manette quand elle est demandée")
	void presentationShowsXboxHelp() {
		preferences.setShowHelpForXboxes(true);

		paint(GameStatus.PROGRAM_PRESENTATION);

		verify(messages).getMessage("help.xbox.title");
	}

	@Test
	@DisplayName("avec une manette branchée, le menu rappelle comment afficher son aide")
	void presentationWithAPadMentionsItsHelp() {
		preferences.setAtLeastOneXboxOneConnected(true);

		paint(GameStatus.PROGRAM_PRESENTATION);

		verify(messages).getMessage("f1OrViewForHelp");
	}

	@Test
	@DisplayName("la salle dessine chaque place, qu'elle ait un personnage ou non")
	void theRoomDrawsItsSeats() {
		when(localRoom.seats()).thenReturn(List.of(
		        new LocalRoom.Seat(InputSource.KEYBOARD_ARROWS, "Ladybug", true),
		        new LocalRoom.Seat(InputSource.XBOX_PAD_1, "Krok", false),
		        new LocalRoom.Seat(InputSource.KEYBOARD_ZQSD, null, false)));
		when(localRoom.ladybugCount()).thenReturn(2);

		paint(GameStatus.PROGRAM_LOBBY, ladybug(LadybugStatus.NORMAL), false);

		verify(ladybugView, atLeastOnce()).getImage(GameMainConstants.POINT_RIGHT, LadybugColor.BLUE);
		verify(messages).getMessage("room.watching");
		verify(localRoom).seats();
		verify(localRoom).isUseful(LocalRoom.RosterButton.ADD);
		verify(localRoom).isLit(LocalRoom.RosterButton.REMOVE);
		verify(messages).getMessage("room.needLadybug");
	}

	@Test
	@DisplayName("Ladybug mourante est dessinée par sa vue d'agonie")
	void dyingLadybugUsesTheDyingView() {
		paint(GameStatus.IN_GAME, ladybug(LadybugStatus.DYING), false);

		verify(ladybugDyingView).nextImage(any());
	}

	@Test
	@DisplayName("Ladybug morte remet sa vue d'agonie à zéro")
	void deadLadybugResetsTheDyingView() {
		paint(GameStatus.IN_GAME, ladybug(LadybugStatus.DEAD), false);

		verify(ladybugDyingView).forget("Ladybug");
	}

	@Test
	@DisplayName("l'écran d'accueil aligne les fantômes au milieu, à deux cases d'écart")
	void presentationLinesUpTheGhosts() {
		var ghosts = List.of(ghost("Zorg"), ghost("Krok"), ghost("Blub"), ghost("Fizz"));
		var images = ghosts.stream().map(ghost -> {
			Image image = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
			when(ghostView.getImage(ghost)).thenReturn(image);
			return image;
		}).toList();
		var graphics = mock(Graphics2D.class);
		when(graphics.create()).thenReturn(mock(Graphics2D.class));
		var snapshot = new GameSnapshot(GameStatus.PROGRAM_STARTING, 1, 0, 1, ladybug(LadybugStatus.NORMAL), ghosts,
		        maze(), false, LevelRendering.LINES_RENDERING, List.of(), List.of());
		view.onApplicationEvent(new EventGameModel(new Object(), snapshot));

		view.paintComponent(graphics);

		var block = GameMainConstants.BLOCK_SIZE;
		var firstX = block - 7 * block / 2; // labyrinthe de 2 cases : milieu à une case
		for (var rank = 0; rank < images.size(); rank++) {
			verify(graphics).drawImage(images.get(rank), firstX + rank * 2 * block, block, view);
		}
	}

	@Test
	@DisplayName("en mode debug, la partie se dessine avec les cercles d'attaque et les cibles")
	void debugModeDrawsAttackCirclesAndTargets() {
		preferences.toggleDebugMode();

		paint(GameStatus.IN_GAME);

		verify(ladybugView).getImage(ORIGIN, LadybugColor.BLUE);
	}

	@Test
	@DisplayName("en mode lampe, un fantôme de l'ordinateur est éclairé comme le décor")
	void lampModeLightsTheGhostLikeTheMaze() {
		when(lampVeil.lightAt(any(), anyDouble(), any())).thenReturn(0.5);

		paint(GameStatus.IN_GAME, ladybug(LadybugStatus.NORMAL), true);

		verify(lampVeil).lightAt(any(), anyDouble(), any());
	}

	@Test
	@DisplayName("la vue prend le focus et écoute le clavier")
	void initListensToTheKeyboard() {
		view.init();

		assertThat(view.isFocusable()).isTrue();
		assertThat(view.getKeyListeners()).contains(keyboardController);
	}

	@Test
	@DisplayName("avant le premier battement, la vue ne dessine que le fond")
	void nothingIsDrawnBeforeTheFirstBeat() {
		var graphics = new BufferedImage(200, 200, BufferedImage.TYPE_INT_RGB).createGraphics();

		view.paintComponent(graphics);
		graphics.dispose();

		verify(messages, never()).getMessage(anyString());
	}
}
