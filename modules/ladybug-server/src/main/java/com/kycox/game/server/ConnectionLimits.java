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

/**
 * Ce qu'un navigateur, ou tous ensemble, n'a pas le droit de dépasser (étape W8c).
 *
 * @param maxConnections     navigateurs connectés en même temps
 * @param messagesPerSecond  messages reçus d'un navigateur par seconde
 * @param unknownCodes       codes de session inconnus essayés par un navigateur
 */
public record ConnectionLimits(int maxConnections, int messagesPerSecond, int unknownCodes) {
	public static final ConnectionLimits DEFAULT = new ConnectionLimits(30, 60, 10);
}
