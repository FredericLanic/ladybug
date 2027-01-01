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

import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import com.kycox.game.constant.sounds.LevelMusic;
import com.kycox.game.constant.sounds.Sounds;

/**
 * Les règles d'écoute communes aux interfaces : la mort de Ladybug coupe tout, les musiques de début et
 * de fin de niveau se font entendre seules, et une musique de niveau qui n'est plus demandée se tait.
 */
public final class SoundRules {
	/** Les musiques qui coupent tous les autres sons. */
	private static final Set<Sounds> SOLOS = EnumSet.of(Sounds.GAME_BEGIN_LEVEL, Sounds.LADYBUG_INTERMISSION);

	/** Les musiques de niveau, toutes vitesses : longues, elles ne s'arrêtent pas assez tôt d'elles-mêmes. */
	private static final Set<Sounds> LEVEL_MUSICS = Arrays.stream(LevelMusic.values())
	        .flatMap(music -> music.tiers().stream()).collect(Collectors.toUnmodifiableSet());

	/**
	 * Ce qu'un battement demande au lecteur de sons.
	 *
	 * @param stopped les sons à couper d'abord
	 * @param played  les sons à jouer ensuite ; un son déjà en cours n'est pas relancé par le lecteur
	 * @param musicDucked la musique de niveau doit se faire plus discrète
	 */
	public record Orders(Set<Sounds> stopped, List<Sounds> played, boolean musicDucked) {
	}

	private SoundRules() {
	}

	/** @param requested les sons demandés par la photo du battement */
	public static Orders ordersFor(List<Sounds> requested) {
		// le son des fantômes apeurés est très discret : la musique lui laisse la place
		return new Orders(stoppedBy(requested), playedAmong(requested), requested.contains(Sounds.GHOST_SCARED));
	}

	private static Set<Sounds> stoppedBy(List<Sounds> requested) {
		var stopped = EnumSet.copyOf(LEVEL_MUSICS);
		stopped.removeAll(requested);
		if (requested.contains(Sounds.LADYBUG_IS_DYING)) {
			stopped.addAll(EnumSet.allOf(Sounds.class));
		}
		requested.stream().filter(SOLOS::contains)
		        .forEach(solo -> stopped.addAll(EnumSet.complementOf(EnumSet.of(solo))));
		return stopped;
	}

	/** Pas de musique de niveau sur un battement de mort ou de jingle. */
	private static List<Sounds> playedAmong(List<Sounds> requested) {
		var silencesMusic = requested.stream()
		        .anyMatch(sound -> sound == Sounds.LADYBUG_IS_DYING || SOLOS.contains(sound));
		return silencesMusic ? requested.stream().filter(sound -> !LEVEL_MUSICS.contains(sound)).toList() : requested;
	}
}
