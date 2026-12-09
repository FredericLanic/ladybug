/**
  Copyright (C) 2021  Frédéric Lanic frederic.lanic@outlook.fr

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
package com.kycox.game.properties;

import lombok.Getter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Les réglages du jeu (chapeau et bandeau des fantômes, peau de Ladybug, volume des
 * personnages), tous écrits « 1 » (oui) ou « 0 » (non). Les valeurs de départ viennent
 * de {@code ladybug.properties} : c'est {@code spring.GamePropertiesConfiguration} qui
 * les lit et les donne au constructeur (étape 8.5c-3), pour que le cœur ne dépende pas
 * de Spring.
 */
public class GameProperties {
	private static final Logger logger = LoggerFactory.getLogger(GameProperties.class);
	private static final String TRUE_PROPERTY = "1";
	private static final String FALSE_PROPERTY = "0";

	private String ghostHat;
	private String ghostsHeadband;
	@Getter
	private String ladybugColor;
	private String ladybugSkin;
	/** Volume des personnages (Ladybug en boule, fantômes en tube) : 1 = oui, 0 = images plates d'origine. */
	private String spritesVolume;

	/**
	 * @param ghostHat       « 1 » si les fantômes portent un chapeau
	 * @param ghostsHeadband « 1 » si les fantômes portent un bandeau
	 * @param ladybugColor   la couleur de Ladybug (inutilisée)
	 * @param ladybugSkin    « 1 » si Ladybug a sa peau
	 * @param spritesVolume  « 1 » si les personnages ont du volume, « 0 » pour les images plates d'origine
	 */
	public GameProperties(String ghostHat, String ghostsHeadband, String ladybugColor, String ladybugSkin,
	        String spritesVolume) {
		this.ghostHat = ghostHat;
		this.ghostsHeadband = ghostsHeadband;
		this.ladybugColor = ladybugColor;
		this.ladybugSkin = ladybugSkin;
		this.spritesVolume = spritesVolume;
	}

	public void changeGhostHat() {
		if (hasGhostHat()) {
			ghostHat = FALSE_PROPERTY;
		} else {
			ghostHat = TRUE_PROPERTY;
		}
	}

	public void changeGhostHeadBand() {
		if (hasGhostHeadBand()) {
			ghostsHeadband = FALSE_PROPERTY;
		} else {
			ghostsHeadband = TRUE_PROPERTY;
		}
	}

	public void changeLadybugSkin() {
		if (hasLadybugSkin()) {
			ladybugSkin = FALSE_PROPERTY;
		} else {
			ladybugSkin = TRUE_PROPERTY;
		}
	}

	private void displayPropertiesInLog() {
		logger.info("Game Properties");
		logger.info("Ladybug color (unused): " + getLadybugColor());
		logger.info("Ladybug skin: " + hasLadybugSkin());
		logger.info("Ghost headband: " + hasGhostHeadBand());
		logger.info("Ghost hat: " + hasGhostHat());
		logger.info("Sprites volume: " + hasSpritesVolume());
	}

	public boolean hasGhostHeadBand() {
		return ghostsHeadband.equals(TRUE_PROPERTY);
	}

	public boolean hasGhostHat() {
		return ghostHat.equals(TRUE_PROPERTY);
	}

	public boolean hasSpritesVolume() {
		return spritesVolume.equals(TRUE_PROPERTY);
	}

	public boolean hasLadybugSkin() {
		return ladybugSkin.equals(TRUE_PROPERTY);
	}

	public void init() {
		displayPropertiesInLog();
	}
}
