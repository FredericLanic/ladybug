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

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Image;
import java.util.Optional;

import com.kycox.game.body.ladybug.LadybugColor;
import com.kycox.game.engine.view.ghost.GhostsBodyImages;
import com.kycox.game.snapshot.LadybugSnapshot;
import com.kycox.game.tools.GameMainConstants;

/**
 * Une ligne de joueur dans une salle : le personnage (image et nom) puis l'appareil ou
 * le nom du joueur. Les deux salles, celle du poste et celle du serveur, la dessinent
 * de la même façon.
 */
final class SeatRowPainter {
	private static final int BLOCK = GameMainConstants.BLOCK_SIZE;
	/** Les lignes d'un joueur sont en plus petit, pour tenir dans 15 cases. */
	private static final float TEXT_SIZE = 24f;
	private static final Color ORGANIZER = Color.yellow;

	/**
	 * Ce qu'une ligne montre.
	 *
	 * @param character   le personnage, {@code null} si le joueur regarde
	 * @param holderLabel l'appareil ou le joueur qui tient ce personnage, déjà écrit
	 * @param organizer   vrai pour celui qui règle la partie
	 */
	record Line(String character, String holderLabel, boolean organizer) {
	}

	/** D'où vient la couleur d'un Ladybug : de la photo de la partie, ou de la salle. */
	@FunctionalInterface
	interface LadybugColors {
		Optional<LadybugColor> of(String name, ScreenFrame frame);
	}

	/** La couleur que donne la photo de la partie au Ladybug de ce nom. */
	static Optional<LadybugColor> fromPhoto(String name, ScreenFrame frame) {
		return frame.snapshot().ladybugs().stream().filter(ladybug -> ladybug.name().equals(name)).findFirst()
		        .map(LadybugSnapshot::color);
	}

	private final CharacterViews characters;
	private final CenteredText text;
	private final ScreenMessages messages;
	private final LadybugColors ladybugColors;

	SeatRowPainter(CharacterViews characters, CenteredText text, ScreenMessages messages,
	        LadybugColors ladybugColors) {
		this.characters = characters;
		this.text = text;
		this.messages = messages;
		this.ladybugColors = ladybugColors;
	}

	void draw(Graphics2D g2d, ScreenFrame frame, Line line, int baseline) {
		g2d.setFont(text.metrics().getFont().deriveFont(TEXT_SIZE));
		g2d.setColor(line.organizer() ? ORGANIZER : Color.white);
		drawImage(g2d, frame, line, baseline);
		drawTexts(g2d, line, baseline);
	}

	private void drawImage(Graphics2D g2d, ScreenFrame frame, Line line, int baseline) {
		imageOf(line.character(), frame)
		        .ifPresent(image -> g2d.drawImage(image, BLOCK, baseline - BLOCK + 4, BLOCK - 4, BLOCK - 4, null));
	}

	private void drawTexts(Graphics2D g2d, Line line, int baseline) {
		var character = line.character();
		g2d.drawString(character == null ? messages.get("room.watching") : label(character), BLOCK * 5 / 2, baseline);
		g2d.drawString(line.holderLabel(), BLOCK * 9, baseline);
	}

	/** Le nom à la façon de la police du jeu : « Zorg » devient « zORG ». */
	private String label(String character) {
		if ("Ladybug".equals(character)) {
			return messages.get("room.ladybug");
		}
		return character.substring(0, 1).toLowerCase() + character.substring(1).toUpperCase();
	}

	/** Le fantôme ou le Ladybug, dans sa couleur. */
	private Optional<Image> imageOf(String character, ScreenFrame frame) {
		return Optional.ofNullable(character).map(name -> ghostImage(name, frame)
		        .orElseGet(() -> ladybugImage(name, frame)));
	}

	private static Optional<Image> ghostImage(String name, ScreenFrame frame) {
		return frame.snapshot().ghosts().stream().filter(ghost -> ghost.name().equals(name)).findFirst()
		        .map(ghost -> GhostsBodyImages.of(ghost.color()).getImage());
	}

	private Image ladybugImage(String name, ScreenFrame frame) {
		var color = ladybugColors.of(name, frame).orElse(LadybugColor.BLUE);
		return characters.ladybug().getImage(GameMainConstants.POINT_RIGHT, color);
	}
}
