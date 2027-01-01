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
package com.kycox.game.constant.sounds;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Les musiques d'ambiance d'un niveau. Chacune existe en quatre vitesses, de la plus calme à la plus
 * rapide : elle accélère à mesure que les gommes sont mangées.
 */
public enum LevelMusic {
	JOYFUL_JUNGLE(Sounds.JOYFUL_JUNGLE_1, Sounds.JOYFUL_JUNGLE_2, Sounds.JOYFUL_JUNGLE_3, Sounds.JOYFUL_JUNGLE_4),
	SKY_BLUE_STREET(Sounds.SKY_BLUE_STREET_1, Sounds.SKY_BLUE_STREET_2, Sounds.SKY_BLUE_STREET_3,
	        Sounds.SKY_BLUE_STREET_4),
	PURE_RACEWAY(Sounds.PURE_RACEWAY_1, Sounds.PURE_RACEWAY_2, Sounds.PURE_RACEWAY_3, Sounds.PURE_RACEWAY_4);

	private static final Set<Sounds> ALL_TIERS = Arrays.stream(values()).flatMap(music -> music.tiers.stream())
	        .collect(Collectors.toUnmodifiableSet());

	private final List<Sounds> tiers;

	LevelMusic(Sounds... tiers) {
		this.tiers = List.of(tiers);
	}

	/** Le morceau dont ce son est l'une des vitesses, s'il en est une. */
	public static Optional<LevelMusic> of(Sounds sound) {
		return Arrays.stream(values()).filter(music -> music.tiers.contains(sound)).findFirst();
	}

	/** Les vitesses de tous les morceaux : ces sons-là tournent en boucle. */
	public static Set<Sounds> allTiers() {
		return ALL_TIERS;
	}

	/** Vrai si ce son est la vitesse d'un morceau, faux pour un effet ou un jingle. */
	public static boolean isLevelMusic(Sounds sound) {
		return ALL_TIERS.contains(sound);
	}

	/** Les quatre vitesses, de la plus calme à la plus rapide. */
	public List<Sounds> tiers() {
		return tiers;
	}

	/** La vitesse à jouer selon la part des gommes déjà mangées, en pourcentage. */
	public Sounds soundFor(int percentEaten) {
		if (percentEaten < 40) {
			return tiers.get(0);
		}
		if (percentEaten < 60) {
			return tiers.get(1);
		}
		return percentEaten < 80 ? tiers.get(2) : tiers.get(3);
	}
}
