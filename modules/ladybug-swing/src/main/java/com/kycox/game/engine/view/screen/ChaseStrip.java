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

import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Rectangle;
import java.util.HashMap;
import java.util.Map;
import java.util.function.LongSupplier;

import com.kycox.game.body.ladybug.LadybugColor;
import com.kycox.game.engine.view.ghost.GhostsBodyImages;
import com.kycox.game.engine.view.images.GhostEyesImages;
import com.kycox.game.engine.view.images.GhostHatImages;
import com.kycox.game.engine.view.images.GhostsColorImages;
import com.kycox.game.engine.view.images.ImageUtils;
import com.kycox.game.engine.view.ladybug.LadybugView;
import com.kycox.game.menu.ChaseFigure;
import com.kycox.game.menu.ChaseFigure.Heading;
import com.kycox.game.menu.ChaseFigure.Role;
import com.kycox.game.menu.MenuChase;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.tools.Position;

/**
 * La poursuite du menu, comme sur la page web : les places viennent de {@link MenuChase}, cette classe y pose les
 * images du jeu (fantômes de couleur à bandana, apeurés au retour, Ladybug qui croque).
 */
public final class ChaseStrip {
	/** La couleur du Ladybug du menu : la poursuite et le titre montrent le même. */
	static final LadybugColor MENU_LADYBUG_COLOR = LadybugColor.BLUE;

	private final LadybugView ladybug;
	private final MenuChase chase;
	private final LongSupplier clock;
	private final long origin;
	/** Les fantômes composés une fois pour toutes : corps, yeux et bandana. */
	private final Map<GhostLook, Image> ghostImages = new HashMap<>();

	private record GhostLook(int rank, boolean scared, Heading heading) {
	}

	/** @param clock l'horloge, en millisecondes ; la poursuite part de sa valeur à la création */
	public ChaseStrip(LadybugView ladybug, MenuChase chase, LongSupplier clock) {
		this.ladybug = ladybug;
		this.chase = chase;
		this.clock = clock;
		this.origin = clock.getAsLong();
	}

	/** La place de la bande à l'écran : ce qui est à redessiner pour faire avancer la poursuite. */
	public static Rectangle areaIn(ScreenFrame frame) {
		return new Rectangle(0, MenuLayout.chaseTop(frame), frame.width(), MenuChase.STRIP_HEIGHT);
	}

	/** Dessine la bande, dont le bord haut est à {@code top}, sur toute la largeur du labyrinthe. */
	void draw(Graphics2D g2d, ScreenFrame frame, int top) {
		var previousClip = g2d.getClip();
		g2d.clipRect(0, top, frame.width(), MenuChase.STRIP_HEIGHT);
		for (var figure : chase.figures(clock.getAsLong() - origin, frame.width())) {
			g2d.drawImage(imageOf(figure), figure.x(), top + figure.y(), frame.observer());
		}
		g2d.setClip(previousClip);
	}

	private Image imageOf(ChaseFigure figure) {
		if (figure.role() == Role.LADYBUG) {
			return ladybug.getChompingImage(figure.mouthFrame(), directionOf(figure.heading()), MENU_LADYBUG_COLOR);
		}
		var scared = figure.role() == Role.SCARED_GHOST;
		// apeurés, les fantômes sont tous gris : une seule image par direction
		return ghostImages.computeIfAbsent(new GhostLook(scared ? 0 : figure.rank(), scared, figure.heading()),
		        ChaseStrip::composeGhost);
	}

	private static Image composeGhost(GhostLook look) {
		var bodies = GhostsBodyImages.values();
		var body = look.scared() ? GhostsColorImages.GHOST_GREY_COLOR.getImage()
		        : bodies[look.rank() % bodies.length].getImage();
		var eyes = look.heading() == Heading.LEFT ? GhostEyesImages.GHOST_LEFT_EYES : GhostEyesImages.GHOST_RIGHT_EYES;
		var face = ImageUtils.appendImages(body, eyes.getImage());
		return ImageUtils.appendImages(face, GhostHatImages.GHOST_HAT.getImage());
	}

	private static Position directionOf(Heading heading) {
		return heading == Heading.LEFT ? GameMainConstants.POINT_LEFT : GameMainConstants.POINT_RIGHT;
	}
}
