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
package com.kycox.game.engine.view.ladybug;

import java.awt.Image;
import java.util.List;

import com.kycox.game.body.ladybug.LadybugColor;
import com.kycox.game.tools.Position;
import com.kycox.game.engine.view.images.LadybugImages;
import com.kycox.game.engine.view.images.TimerView;
import com.kycox.game.launcher.GuiComponent;
import com.kycox.game.properties.GameProperties;

import jakarta.annotation.PostConstruct;

import javax.swing.Timer;

/** Ladybug en jeu : la bouche s'ouvre et se ferme au rythme de sa minuterie. */
@GuiComponent
public class LadybugView extends LadybugCommun implements TimerView {
	/** Les images de la bouche qui s'ouvre et se ferme, dans l'ordre. */
	private static final List<LadybugImages> MOUTH = List.of(LadybugImages.LADYBUG_UP_FULL,
	        LadybugImages.LADYBUG_UP_1, LadybugImages.LADYBUG_UP_2, LadybugImages.LADYBUG_UP_1,
	        LadybugImages.LADYBUG_UP_FULL);
	/** Les quatre images de la poursuite du menu : la bouche se ferme puis s'ouvre, sans la répétition de la fin. */
	private static final List<LadybugImages> CHOMP = MOUTH.subList(0, 4);
	/** La même pour tous les Ladybug : ils croquent au même rythme. */
	private int step;

	/** @param gameProperties les réglages : peau de Ladybug et volume des personnages */
	public LadybugView(GameProperties gameProperties) {
		super(gameProperties);
	}

	public Image getImage(Position direction, LadybugColor color) {
		return dressed(currentFrame().getImage(color), direction);
	}

	/**
	 * L'image de la bouche à un temps de la poursuite du menu, qui compte lui-même ses images au lieu de suivre la minuterie.
	 *
	 * @param mouthFrame l'image de la bouche, de 0 à 3
	 */
	public Image getChompingImage(int mouthFrame, Position direction, LadybugColor color) {
		return dressed(CHOMP.get(mouthFrame).getImage(color), direction);
	}

	LadybugImages currentFrame() {
		return MOUTH.get(step);
	}

	@Override
	public void doAction() {
		step = (step + 1) % MOUTH.size();
	}

	@PostConstruct
	private void init() {
		var timer = createTimer();
		timer.start();
	}
}
