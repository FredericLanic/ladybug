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
package com.kycox.game.engine.view.sound;

import com.kycox.game.constant.sounds.Sounds;
import com.kycox.game.engine.event.EventGameModel;
import com.kycox.game.launcher.GuiComponent;
import com.kycox.game.preferences.LocalPreferences;
import com.kycox.game.snapshot.GameSnapshot;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationListener;

import java.util.Arrays;
import java.util.Objects;

/**
 * Joue sur ce poste les sons demandés par la photo de chaque battement, ou coupe tout si le joueur
 * a désactivé le son.
 */
@GuiComponent
public class GameSounds implements ApplicationListener<EventGameModel> {
	private static final Logger logger = LoggerFactory.getLogger(GameSounds.class);
	/** La photo du dernier battement : les sons qu'il demande (4.6). */
	private GameSnapshot snapshot;
	/** Réglages de ce poste : son coupé ou non (4.5). */
	private final LocalPreferences localPreferences;
	/** Les clips de ce poste (chargement, arrêt). */
	private final SoundClips soundClips;

	public GameSounds(LocalPreferences localPreferences, SoundClips soundClips) {
		this.soundClips = soundClips;
		this.localPreferences = localPreferences;
	}

	/**
	 * Précharge tous les sons au démarrage du jeu, pour qu'aucun chargement ne
	 * provoque de saccade pendant la partie (choix d'origine de Frédéric). Fait ici,
	 * dans l'interface (profil « gui »), et non dans {@link Sounds} : le modèle et
	 * les tests n'ont ainsi jamais besoin de carte son.
	 */
	@PostConstruct
	void preloadSounds() {
		var loaded = soundClips.preloadAll();
		logger.info("Sounds preloaded: {}/{}", loaded, Sounds.values().length);
	}

	public void playSounds() {
		if (snapshot.hasSound(Sounds.LADYBUG_IS_DYING)) {
			stopAllSounds();
		}
		// Les musiques de début de niveau et d'entracte doivent être entendues seules.
		if (snapshot.hasSound(Sounds.GAME_BEGIN_LEVEL)) {
			stopAllSoundsExcept(Sounds.GAME_BEGIN_LEVEL);
		}
		if (snapshot.hasSound(Sounds.LADYBUG_INTERMISSION)) {
			stopAllSoundsExcept(Sounds.LADYBUG_INTERMISSION);
		}

		Arrays.stream(Sounds.values()).filter(snapshot::hasSound)
				.map(soundClips::clipOf)
				.filter(Objects::nonNull) // pas de sortie audio : on reste muet
				.forEach(ListenSound::play);
	}

	private void stopAllSounds() {
		Arrays.stream(Sounds.values()).forEach(soundClips::stop);
	}

	private void stopAllSoundsExcept(Sounds exceptSound) {
		Arrays.stream(Sounds.values())
				.filter(sound -> !sound.equals(exceptSound))
				.forEach(soundClips::stop);
	}

	@Override
	public void onApplicationEvent(EventGameModel event) {
		snapshot = event.getSnapshot();
		if (localPreferences.isSoundActive()) {
			playSounds();
		} else {
			stopAllSounds();
		}
	}
}
