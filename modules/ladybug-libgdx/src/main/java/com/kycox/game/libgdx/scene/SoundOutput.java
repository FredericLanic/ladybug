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
package com.kycox.game.libgdx.scene;

import com.kycox.game.constant.sounds.Sounds;

/** La sortie audio de la plate-forme : elle sait jouer un son, {@link GameAudio} sait quand. */
public interface SoundOutput {

	/** @return faux si le son n'a pas pu partir (fichier absent, chargement non fini) */
	boolean play(Sounds sound);

	void stop(Sounds sound);

	/**
	 * Lance une musique en boucle.
	 *
	 * @param fromSeconds l'endroit de la boucle d'où partir
	 * @return faux si elle n'a pas pu partir
	 */
	boolean loop(Sounds music, float fromSeconds);

	/** @return l'endroit de la boucle en cours, en secondes */
	float positionSeconds(Sounds music);

	/** @param volume de 0 (muet) à 1 (plein) */
	void setVolume(Sounds music, float volume);

	/** Suspend tout ce qui joue. */
	void pause();

	/** Reprend ce que {@link #pause()} a suspendu. */
	void resume();

	/** Libère les sons chargés. */
	default void dispose() {
	}

	/** Pour jouer sans son. */
	static SoundOutput silent() {
		return new SoundOutput() {
			@Override
			public boolean play(Sounds sound) {
				return false;
			}

			@Override
			public void stop(Sounds sound) {
				// rien ne joue
			}

			@Override
			public boolean loop(Sounds music, float fromSeconds) {
				return false;
			}

			@Override
			public float positionSeconds(Sounds music) {
				return 0;
			}

			@Override
			public void setVolume(Sounds music, float volume) {
				// rien ne joue
			}

			@Override
			public void pause() {
				// rien ne joue
			}

			@Override
			public void resume() {
				// rien n'a été suspendu
			}
		};
	}
}
