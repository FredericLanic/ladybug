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

import static com.kycox.game.tools.GameMainConstants.BLOCK_SIZE;

import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.List;

import com.kycox.game.engine.message.LadybugMessagesBundle;
import com.kycox.game.snapshot.GameSnapshot;
import com.kycox.game.snapshot.LivesSnapshot;

/** Le bandeau sous le labyrinthe et les messages au milieu. */
final class HudTexts {
	/** La hauteur du bandeau, en pixels. */
	static final int BANNER_HEIGHT = BLOCK_SIZE;
	private static final int WHITE = 0xffffff;
	private static final int GOLD = 0xffd700;

	private final LadybugMessagesBundle messages;

	HudTexts(LadybugMessagesBundle messages) {
		this.messages = messages;
	}

	List<Label> of(GameSnapshot snapshot, int width, int height) {
		var labels = new ArrayList<Label>();
		var lives = snapshot.lives().stream().mapToInt(LivesSnapshot::leftLifes).sum();
		var banner = String.join("     ", text("hud.level", snapshot.numLevel()), text("hud.score", snapshot.score()),
		        text("hud.lives", lives));
		labels.add(new Label(banner, width / 2f, height + BANNER_HEIGHT / 2f, WHITE));
		var message = messageOf(snapshot);
		if (!message.isEmpty()) {
			labels.add(new Label(message, width / 2f, height / 2f, GOLD));
		}
		return labels;
	}

	/** Le bandeau reste ; l'invitation à reprendre prend la place du message. */
	List<Label> paused(List<Label> labels, int width, int height) {
		return List.of(labels.get(0), new Label(text("hud.pause"), width / 2f, height / 2f, GOLD));
	}

	private String messageOf(GameSnapshot snapshot) {
		return switch (snapshot.status()) {
		case LEVEL_STARTING -> openingOf(snapshot);
		case GAME_WINNING, GAME_WON -> text("hud.won");
		case GAME_ENDING, GAME_END -> text("hud.gameOver");
		case PROGRAM_PRESENTATION, PROGRAM_PRESENTATION_START -> text("hud.restart");
		default -> "";
		};
	}

	private String openingOf(GameSnapshot snapshot) {
		return switch (snapshot.opening()) {
		case LEVEL -> text("hud.level", snapshot.numLevel());
		case READY -> text("hud.ready");
		case THREE -> "3";
		case TWO -> "2";
		case ONE -> "1";
		case NONE -> "";
		};
	}

	private String text(String key, Object... arguments) {
		return MessageFormat.format(messages.getMessage(key), arguments);
	}
}
