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
package com.kycox.game.presentation.intro;

/** La musique de l'intro, jouée par chaque version avec ses propres moyens. */
public interface IntroMusic {
	/** Le fichier, dans les ressources du cœur. */
	String FILE = "sound/wav/intro_music.wav";

	/** Rien si le son est coupé ou le fichier illisible : l'intro reste muette. */
	void play();

	/** Sans effet si rien ne joue. */
	void stop();
}
