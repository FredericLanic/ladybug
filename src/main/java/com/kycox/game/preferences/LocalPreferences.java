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
package com.kycox.game.preferences;

import com.kycox.game.tools.GameMainConstants;
import com.kycox.game.tools.Position;
import java.util.concurrent.atomic.AtomicBoolean;

import lombok.Getter;
import lombok.Setter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Les réglages propres à ce poste, qui ne changent rien à la partie : son, aides
 * à l'écran, mode debug, présence d'une manette.
 *
 * <p>Étape 4.5 : ces réglages vivaient dans le modèle du jeu ({@code GameModel}).
 * Les contrôleurs les écrivent et les vues (et les sons) les lisent directement,
 * sans passer par le modèle. En réseau (étape 9), chaque joueur aura les siens,
 * alors que le modèle sera partagé. Le chapeau, le bandeau et le skin restent
 * dans {@code GameProperties}, lus depuis {@code ladybug.properties}.</p>
 */
@Component
public class LocalPreferences {
	private static final Logger logger = LoggerFactory.getLogger(LocalPreferences.class);

	@Getter
	@Setter
	private boolean showHelpForKeys = false;
	@Getter
	@Setter
	private boolean showHelpForXboxes = false;
	@Getter
	private boolean soundActive = true;
	@Getter
	private boolean debugMode = false;
	@Getter
	@Setter
	private boolean atLeastOneXboxOneConnected = false;
	/**
	 * Prototype FPS : vrai quand la partie est vue à la première personne. Éteint par défaut. Un
	 * {@code AtomicBoolean} : la bascule lit puis écrit, ce qu'un simple {@code volatile} ne fait pas
	 * d'un seul tenant.
	 */
	private final AtomicBoolean fpsView = new AtomicBoolean(false);
	/**
	 * Prototype FPS : direction vers laquelle regarde la caméra (une des quatre directions
	 * du jeu). Elle suit la direction réelle de Ladybug et sert de repère aux commandes relatives.
	 */
	@Getter
	private volatile Position fpsHeading = GameMainConstants.POINT_UP;

	/**
	 * Touche F2 (ou croix haut de la manette) : coupe ou remet le son.
	 *
	 * @return le nouvel état du son, pour l'annoncer à l'écran
	 */
	public boolean toggleSound() {
		logger.info("startStopSoundActive : " + soundActive);
		soundActive = !soundActive;
		return soundActive;
	}

	/** Touche Entrée : affiche ou cache les informations de debug. */
	public void toggleDebugMode() {
		debugMode = !debugMode;
	}

	/** Touche F8 : passe de la vue du dessus à la vue à la première personne, et inversement. */
	public void toggleFpsView() {
		// bascule atomique : on ne change la valeur que si personne ne l'a changée entre-temps
		boolean before;
		do {
			before = fpsView.get();
		} while (!fpsView.compareAndSet(before, !before));
	}

	/** Vrai quand la partie est vue à la première personne (touche F8). */
	public boolean isFpsView() {
		return fpsView.get();
	}

	/**
	 * La caméra FPS se tourne vers la direction où va Ladybug. Une direction nulle (Ladybug à
	 * l'arrêt, pas encore partie) est ignorée : la caméra garde son cap.
	 */
	public void followFpsHeading(Position viewDirection) {
		if (!GameMainConstants.POINT_ZERO.equals(viewDirection)) {
			fpsHeading = viewDirection;
		}
	}
}
