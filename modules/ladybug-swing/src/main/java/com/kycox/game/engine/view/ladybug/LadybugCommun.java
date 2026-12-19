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
import com.kycox.game.engine.view.images.ImageUtils;
import com.kycox.game.engine.view.images.LadybugImages;
import com.kycox.game.properties.GameProperties;
import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.tools.Position;

import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.Setter;

import java.awt.*;
import java.util.HashMap;
import java.util.Map;

/**
 * Ce que les vues de Ladybug ont en commun : l'image courante, tournée selon la
 * direction, avec sa peau et son volume selon les réglages.
 */
public abstract class LadybugCommun {
	@Getter
	@Setter
	private BodyImg bodyUpCurrent;
	private final Map<Position, Integer> convertPointToDegrees = new HashMap<>();

	private final GameProperties gameProperties;

	/** @param gameProperties les réglages : peau de Ladybug et volume des personnages */
	protected LadybugCommun(GameProperties gameProperties) {
		this.gameProperties = gameProperties;
	}

	protected void addConvertPointToDegrees(Position point, Integer integer) {
		convertPointToDegrees.put(point, integer);
	}

	public Image getImage(Position direction) {
		return rotatedWithSkinAndVolume(bodyUpCurrent.getImage(), direction);
	}

	/**
	 * Image « vers le haut » avec son skin, tournée, puis éclairée en boule.
	 * L'éclairage est posé <b>après</b> la rotation : la lumière reste fixe sur
	 * l'écran (haut gauche, comme les fantômes) et l'ombre tombe toujours du même
	 * côté, quelle que soit la direction de Ladybug.
	 */
	private Image rotatedWithSkinAndVolume(Image upImage, Position direction) {
		var withSkin = gameProperties.hasLadybugSkin()
		        ? ImageUtils.appendImages(upImage, GameImages.LADYBUG_PLUGIN_OX_UP.getImage())
		        : upImage;
		var rotated = ImageUtils.rotateImage(withSkin, convertPointToDegrees.get(direction));
		return gameProperties.hasSpritesVolume() ? BallLighting.apply(rotated) : rotated;
	}

	public Image getStaticView() {
		return rotatedWithSkinAndVolume(LadybugImages.LADYBUG_UP_2.getImage(), GameMainConstants.POINT_RIGHT);
	}

	@PostConstruct
	private void initConvertPointToDegrees() {
		convertPointToDegrees.put(GameMainConstants.POINT_UP, 0);
		convertPointToDegrees.put(GameMainConstants.POINT_ZERO, 0);
		convertPointToDegrees.put(GameMainConstants.POINT_LEFT, 90);
		convertPointToDegrees.put(GameMainConstants.POINT_RIGHT, -90);
		convertPointToDegrees.put(GameMainConstants.POINT_DOWN, 180);
	}

	protected void setNextImage() {
		bodyUpCurrent = bodyUpCurrent.getNext();
	}
}
