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
import com.kycox.game.menu.ClickZones.Bounds;
import com.kycox.game.snapshot.LadybugSnapshot;
import com.kycox.game.tools.GameMainConstants;

/**
 * Une ligne de joueur dans une salle : le personnage (image et nom) puis l'appareil ou
 * le nom du joueur. Les deux salles, celle du poste et celle du serveur, la dessinent
 * de la même façon.
 */
final class SeatRowPainter {
	/** L'image du personnage, carrée. */
	private static final int ICON_SIZE = 20;
	private static final int GAP = 8;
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

	/** @param row la ligne, de la marge gauche à la marge droite du cadre */
	void draw(Graphics2D g2d, ScreenFrame frame, Line line, Bounds row) {
		var metrics = text.metrics();
		var baseline = MenuLayout.baselineIn(metrics, row.y(), row.height());
		g2d.setFont(metrics.getFont());
		g2d.setColor(line.organizer() ? ORGANIZER : Color.white);
		imageOf(line.character(), frame)
		        .ifPresent(image -> g2d.drawImage(image, row.x(), row.y() + (row.height() - ICON_SIZE) / 2, ICON_SIZE,
		                ICON_SIZE, null));
		g2d.drawString(nameOf(line.character()), row.x() + ICON_SIZE + GAP, baseline);
		g2d.drawString(line.holderLabel(),
		        row.x() + row.width() - metrics.stringWidth(line.holderLabel()), baseline);
	}

	private String nameOf(String character) {
		if (character == null) {
			return messages.get("room.watching");
		}
		return "Ladybug".equals(character) ? messages.get("room.ladybug") : character;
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
