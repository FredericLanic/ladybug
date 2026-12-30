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
package com.kycox.game.engine.view.screen;

import java.util.EnumMap;
import java.util.Map;

import com.kycox.game.constant.game.GameStatus;
import com.kycox.game.engine.controller.ClientMode;
import com.kycox.game.engine.controller.LocalRoom;
import com.kycox.game.preferences.LocalPreferences;
import com.kycox.game.menu.ClickZones;
import com.kycox.game.menu.CopyFeedback;
import com.kycox.game.menu.DesktopMenu;

/**
 * La fabrique des écrans : un écran par état du jeu qui en a un, sinon la partie. Dans la salle
 * d'une session du serveur, l'écran de cette salle passe avant : le jeu du poste reste au menu.
 */
public final class GameScreens {
	private final Map<GameStatus, GameScreen> screens = new EnumMap<>(GameStatus.class);
	private final GameScreen inGame;
	private final GameScreen onlineRoom;
	private final ClientMode mode;

	public GameScreens(CharacterViews characters, BodiesDrawing bodies, CenteredText text, ScreenMessages messages,
	        GamePopups popups, LocalPreferences preferences, DesktopMenu menu, LocalRoom room,
	        ClientMode mode, ChaseStrip chaseStrip, ClickZones clickZones, CopyFeedback copyFeedback,
	        Runnable toggleSound) {
		this.mode = mode;
		var menuText = text.withFont(MenuLayout.TEXT_FONT);
		var soundButton = new SoundButton(menuText, preferences, toggleSound, clickZones);
		var roomMenu = new RoomMenu(menu, new MenuColumn(menuText, characters.ladybug()), chaseStrip, menuText,
		        messages, clickZones, soundButton);
		onlineRoom = new OnlineRoomScreen(mode, characters, menuText, messages,
		        new CopyRow(menuText, clickZones, copyFeedback), roomMenu, clickZones);
		inGame = new InGameScreen(characters, bodies, popups);
		var gameOver = new GameOverScreen(bodies, text, messages);
		var victory = new VictoryScreen(text, messages);
		var presentation = new PresentationScreen(bodies, text, messages, preferences,
		        new MenuScreen(menu, text, messages, preferences, characters.ladybug(), clickZones, soundButton),
		        chaseStrip);
		// le démarrage montre déjà le menu : pas d'écran d'accueil, ni de labyrinthe entre les deux
		screens.put(GameStatus.PROGRAM_STARTING, presentation);
		screens.put(GameStatus.PROGRAM_PRESENTATION_START, presentation);
		screens.put(GameStatus.PROGRAM_PRESENTATION, presentation);
		screens.put(GameStatus.ASK_FORCE_END_GAME,
		        new AskForceEndScreen(bodies, characters.ladybug(), text, messages));
		screens.put(GameStatus.LEVEL_STARTING, new LevelStartScreen(bodies, characters.ladybug(), text, messages));
		screens.put(GameStatus.PROGRAM_LOBBY,
		        new RoomScreen(roomMenu, new LocalRoomPart(room, characters, menuText, messages, clickZones)));
		screens.put(GameStatus.GAME_ENDING, gameOver);
		screens.put(GameStatus.GAME_END, gameOver);
		screens.put(GameStatus.GAME_WON, victory);
		screens.put(GameStatus.GAME_WINNING, victory);
		screens.put(GameStatus.LEVEL_ENDING, new LevelEndScreen(text, messages));
	}

	public GameScreen screenFor(GameStatus status) {
		if (mode.onlineRoom().isPresent() && !mode.inOnlineGame()) {
			return onlineRoom;
		}
		return screens.getOrDefault(status, inGame);
	}
}
