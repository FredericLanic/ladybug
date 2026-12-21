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
package com.kycox.game.menu;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.LongSupplier;

/**
 * Les boutons « copier » de la salle en ligne : ils copient, puis montrent une coche pendant une seconde, comme sur
 * la page web. Ne connaît ni écran ni technique de presse-papiers.
 */
public final class CopyFeedback {
	/** Ce que copient les boutons. */
	public enum Target {
		/** Le code de la session. */
		CODE,
		/** Le lien d'invitation. */
		LINK
	}

	/** La durée de la coche, en millisecondes. */
	public static final long CHECK_MILLIS = 1000;

	private final ClipboardPort clipboard;
	private final LongSupplier clock;
	private final Map<Target, Long> copiedAt = new EnumMap<>(Target.class);

	/** @param clock l'horloge, en millisecondes */
	public CopyFeedback(ClipboardPort clipboard, LongSupplier clock) {
		this.clipboard = clipboard;
		this.clock = clock;
	}

	/** Copie le texte ; la coche ne s'affiche que si le presse-papiers l'a pris. */
	public void copy(Target target, String text) {
		if (clipboard.copy(text)) {
			copiedAt.put(target, clock.getAsLong());
		}
	}

	/** @return vrai pendant la seconde qui suit une copie réussie de ce bouton */
	public boolean justCopied(Target target) {
		var time = copiedAt.get(target);
		return time != null && clock.getAsLong() - time < CHECK_MILLIS;
	}
}
