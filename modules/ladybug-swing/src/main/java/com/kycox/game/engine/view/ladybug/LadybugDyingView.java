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

import com.kycox.game.snapshot.LadybugSnapshot;
import com.kycox.game.engine.view.images.GameImages;
import com.kycox.game.engine.view.images.LadybugImages;
import com.kycox.game.launcher.GuiComponent;
import com.kycox.game.properties.GameProperties;
import com.kycox.game.tools.GameMainConstants;

import jakarta.annotation.PostConstruct;

import java.awt.Image;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * La cinématique de la mort d'un Ladybug : il se vide image après image, le temps
 * du son. Chacun a son compteur, car en équipe ils meurent à des moments différents.
 */
@GuiComponent
public class LadybugDyingView extends LadybugCommun {
	/** Les images de l'agonie, dans l'ordre : de Ladybug entier à presque rien. */
	private static final List<LadybugImages> AGONY = List.of(LadybugImages.LADYBUG_UP_FULL,
	        LadybugImages.LADYBUG_UP_1, LadybugImages.LADYBUG_UP_2, LadybugImages.LADYBUG_UP_3,
	        LadybugImages.LADYBUG_UP_4, LadybugImages.LADYBUG_UP_5, LadybugImages.LADYBUG_UP_6,
	        LadybugImages.LADYBUG_UP_7, LadybugImages.LADYBUG_UP_8, LadybugImages.LADYBUG_UP_9);
	/** Battements écoulés depuis le début de chaque agonie, par nom de Ladybug. */
	private final Map<String, Integer> elapsedBeats = new HashMap<>();

	/** @param gameProperties les réglages : peau de Ladybug et volume des personnages */
	public LadybugDyingView(GameProperties gameProperties) {
		super(gameProperties);
	}

	/** Avance d'un battement l'agonie de ce Ladybug et donne son image. */
	public Image nextImage(LadybugSnapshot ladybug) {
		int beats = elapsedBeats.merge(ladybug.name(), 1, Integer::sum);
		var elapsed = (long) beats * GameMainConstants.PACE;
		var image = elapsed < ladybug.agonyDuration()
		        ? AGONY.get((int) (elapsed * AGONY.size() / ladybug.agonyDuration())).getImage(ladybug.color())
		        : GameImages.EMPTY.getImage();
		return dressed(image, ladybug.viewDirection());
	}

	/** Ce Ladybug n'agonise plus : sa prochaine agonie repartira du début. */
	public void forget(String name) {
		elapsedBeats.remove(name);
	}
}
