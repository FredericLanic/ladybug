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

import com.kycox.game.engine.view.body.BodyImg;
import com.kycox.game.engine.view.images.GameImages;
import com.kycox.game.engine.view.images.LadybugImages;
import com.kycox.game.launcher.GuiComponent;
import com.kycox.game.properties.GameProperties;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.tools.Position;

import jakarta.annotation.PostConstruct;

import java.awt.Image;
import java.util.List;
import java.util.stream.Stream;

/** La cinématique de la mort de Ladybug : elle se vide image après image, le temps du son. */
@GuiComponent
public class LadybugDyingView extends LadybugCommun {
	/** Battements écoulés depuis le début de l'agonie. */
	private int elapsedBeats;
	/** Durée de l'agonie, lue dans la photo de la partie (4.6c). */
	private long agonyDuration;
	private final BodyImg empty = new BodyImg(GameImages.EMPTY.getImage());
	/** Les images de l'agonie, dans l'ordre : de Ladybug entière à presque rien. */
	private final List<BodyImg> agony = Stream.of(LadybugImages.LADYBUG_UP_FULL, LadybugImages.LADYBUG_UP_1,
	        LadybugImages.LADYBUG_UP_2, LadybugImages.LADYBUG_UP_3, LadybugImages.LADYBUG_UP_4,
	        LadybugImages.LADYBUG_UP_5, LadybugImages.LADYBUG_UP_6, LadybugImages.LADYBUG_UP_7,
	        LadybugImages.LADYBUG_UP_8, LadybugImages.LADYBUG_UP_9).map(image -> new BodyImg(image.getImage())).toList();

	/** @param gameProperties les réglages : peau de Ladybug et volume des personnages */
	public LadybugDyingView(GameProperties gameProperties) {
		super(gameProperties);
	}

	@PostConstruct
	public void init() {
		setBodyUpCurrent(agony.getFirst());
		elapsedBeats = 0;
	}

	@PostConstruct
	private void initUpDirection() {
		addConvertPointToDegrees(GameMainConstants.POINT_UP, 0);
	}

	/**
	 * Un battement de plus pendant l'agonie. Les images se répartissent sur toute sa
	 * durée, celle du son de la mort.
	 *
	 * @param agonyDuration durée de l'agonie (photo de la partie), en millisecondes
	 */
	public void inProgress(long agonyDuration) {
		this.agonyDuration = agonyDuration;
		elapsedBeats++;
	}

	@Override
	public Image getImage(Position direction) {
		setBodyUpCurrent(currentImage());
		return super.getImage(direction);
	}

	/** L'image du moment ; vide une fois la durée écoulée (ou sans durée). */
	private BodyImg currentImage() {
		var elapsed = (long) elapsedBeats * GameMainConstants.PACE;
		return elapsed < agonyDuration ? agony.get((int) (elapsed * agony.size() / agonyDuration)) : empty;
	}
}
