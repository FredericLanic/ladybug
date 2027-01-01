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
package com.kycox.game.presentation;

import com.kycox.game.constant.sounds.LevelMusic;
import com.kycox.game.constant.sounds.Sounds;

/**
 * Où reprendre une musique de niveau. Les vitesses d'un morceau ont les mêmes mesures : la part de la
 * boucle déjà jouée vaut pour toutes, mais pas pour un autre morceau.
 */
public final class MusicResume {
	private LevelMusic stoppedTrack;
	private double stoppedShare;

	/**
	 * @param music       la vitesse qu'on arrête
	 * @param playedShare la part de sa boucle déjà jouée, entre 0 et 1
	 */
	public void remember(Sounds music, double playedShare) {
		stoppedTrack = trackOf(music);
		stoppedShare = playedShare;
	}

	/** @return la part de la boucle à sauter au départ de cette vitesse */
	public double shareFor(Sounds music) {
		return trackOf(music) == stoppedTrack ? stoppedShare : 0;
	}

	private static LevelMusic trackOf(Sounds music) {
		return LevelMusic.of(music).orElseThrow();
	}
}
