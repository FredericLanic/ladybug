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
package com.kycox.game.server;

import java.util.List;
import java.util.Objects;

import com.kycox.game.protocol.ServerMessage.Frame;
import com.kycox.game.protocol.ServerMessage.FrameDelta;

/**
 * Calcule ce qui a changé entre deux images (étape W10) : le poids d'une image
 * tombe de 12 Ko à environ 2 Ko, car le contenu des cases ne change presque jamais.
 */
final class FrameDiffer {

	private FrameDiffer() {
	}

	/**
	 * L'image en différence. Un champ identique à celui de {@code previous} reste
	 * {@code null}. Les sons et les messages de score ne durent qu'une image : ils ne
	 * sont écrits que s'il y en a, et leur absence veut dire « aucun ».
	 */
	static FrameDelta diff(Frame previous, Frame current) {
		return new FrameDelta(current.layoutVersion(), changed(previous.status(), current.status()),
		        changed(previous.numLevel(), current.numLevel()), changed(previous.score(), current.score()),
		        changed(previous.nbrPlayers(), current.nbrPlayers()), changed(previous.ladybugs(), current.ladybugs()),
		        changed(previous.team(), current.team()), changed(previous.ghostLives(), current.ghostLives()),
		        changed(previous.ghosts(), current.ghosts()), changed(previous.litLampMode(), current.litLampMode()),
		        changed(previous.lamps(), current.lamps()), changed(previous.contents(), current.contents()),
		        changed(previous.doors(), current.doors()), changed(previous.revealedCells(), current.revealedCells()),
		        changed(previous.revealedWalls(), current.revealedWalls()), notEmpty(current.scoreMessages()),
		        notEmpty(current.sounds()), changed(previous.opening(), current.opening()));
	}

	private static <T> T changed(T before, T after) {
		return Objects.equals(before, after) ? null : after;
	}

	private static <T> List<T> notEmpty(List<T> list) {
		return list.isEmpty() ? null : list;
	}
}
